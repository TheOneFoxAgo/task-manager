from typing import Annotated

from fastapi import APIRouter, Request, Response
from fastapi.responses import JSONResponse
from psycopg.errors import UniqueViolation
from pydantic import BaseModel, Field, StrictStr, StringConstraints, field_validator, model_validator

from auth.basic import basic_credentials, password_matches, require_server_admin
from auth.team import managed_team, not_found
from models.entities import Team, TeamMember
from repositories.postgresql.teams import PostgresTeamMemberRepository, PostgresTeamRepository

router = APIRouter()
Name = Annotated[str, StringConstraints(strict=True, min_length=1, max_length=100)]


class TeamCreate(BaseModel):
    name: Name
    members: Annotated[list[Name], Field(min_length=1, max_length=100)]
    creatorName: Name
    description: Annotated[StrictStr, Field(max_length=2000)] | None = None

    @field_validator("description", mode="before")
    @classmethod
    def validate_description(cls, value):
        if value is None:
            raise ValueError("description must be a string when supplied")
        return value

    @model_validator(mode="after")
    def validate_members(self):
        if len(set(self.members)) != len(self.members):
            raise ValueError("Member names must be unique")
        if self.creatorName not in self.members:
            raise ValueError("creatorName must be included in members")
        return self


def create_team(db, data: TeamCreate, admin_login: str) -> None:
    teams = PostgresTeamRepository(db)
    members = PostgresTeamMemberRepository(db)
    with db.transaction():
        team_id = teams.create(Team(name=data.name, description=data.description))
        for name in data.members:
            members.create(TeamMember(
                team_id=team_id,
                name=name,
                admin_login=admin_login if name == data.creatorName else None,
            ))


@router.post("/api/v1/teams", status_code=201)
def post_team(data: TeamCreate, request: Request):
    login = require_server_admin(request)
    if isinstance(login, JSONResponse):
        return login
    db = request.app.state.db
    try:
        create_team(db, data, login)
    except UniqueViolation as error:
        if error.diag.constraint_name != "team_name_key":
            raise
        return JSONResponse({"code": "validation_error", "message": "Team name already exists"}, status_code=400)
    result = {"name": data.name, "isAdmin": True, "membersCount": len(data.members)}
    if data.description is not None:
        result["description"] = data.description
    return result

@router.get("/api/v1/teams/{teamId}/members")
def list_team_members(teamId: str, request: Request):
    credentials = basic_credentials(request.headers.get("authorization", ""))
    unauthorized = JSONResponse(
        {"code": "unauthorized", "message": "Invalid credentials"},
        status_code=401, headers={"WWW-Authenticate": "Basic"},
    )
    if credentials is None:
        return unauthorized
    db = request.app.state.db
    if db is None:
        return JSONResponse({"code": "unavailable", "message": "Database is not configured"}, status_code=503)

    login, digest = credentials
    members = PostgresTeamMemberRepository(db)
    with db.transaction():
        team = PostgresTeamRepository(db).get_by_name(teamId)
        if request.app.state.authentication.verify_admin_basic(login, digest):
            allowed = team is not None and members.team_admin_exists(team.id, login)
        else:
            local = members.get_by_team_and_name(team.id, login) if team else None
            local_hash = local.password_hash if local else None
            allowed = bool(local_hash and password_matches(local_hash, digest))
            if not allowed and not any(
                password_matches(stored_hash, digest)
                for stored_hash in members.password_hashes_by_name(login)
                if stored_hash != local_hash
            ):
                return unauthorized
        if team is None:
            return JSONResponse({"code": "not_found", "message": "Team not found"}, status_code=404)
        if not allowed:
            return JSONResponse({"code": "forbidden", "message": "Team membership required"}, status_code=403)
        return [{"name": member.name} for member in members.list_by_team(team.id)]


class MemberInput(BaseModel):
    name: Name


def name_conflict(error: UniqueViolation):
    if error.diag.constraint_name != "uq_team_member_name":
        raise error
    return JSONResponse({"code": "name_conflict", "message": "Member name already exists"}, status_code=409)


@router.post("/api/v1/teams/{teamId}/members", status_code=201)
def add_member(teamId: str, data: MemberInput, request: Request):
    login = require_server_admin(request)
    if isinstance(login, JSONResponse):
        return login
    db = request.app.state.db
    members = PostgresTeamMemberRepository(db)
    try:
        with db.transaction():
            team = managed_team(db, members, teamId, login)
            if isinstance(team, JSONResponse):
                return team
            members.create(TeamMember(team_id=team.id, name=data.name))
    except UniqueViolation as error:
        return name_conflict(error)
    return {"name": data.name}


@router.patch("/api/v1/teams/{teamId}/members/{memberId}")
def rename_member(teamId: str, memberId: str, data: MemberInput, request: Request):
    login = require_server_admin(request)
    if isinstance(login, JSONResponse):
        return login
    db = request.app.state.db
    members = PostgresTeamMemberRepository(db)
    try:
        with db.transaction():
            team = managed_team(db, members, teamId, login)
            if isinstance(team, JSONResponse):
                return team
            if not members.rename_by_name(team.id, memberId, data.name):
                return not_found()
    except UniqueViolation as error:
        return name_conflict(error)
    return {"name": data.name}


@router.delete("/api/v1/teams/{teamId}/members/{memberId}", status_code=204)
def remove_member(teamId: str, memberId: str, request: Request) -> Response:
    login = require_server_admin(request)
    if isinstance(login, JSONResponse):
        return login
    db = request.app.state.db
    members = PostgresTeamMemberRepository(db)
    with db.transaction():
        team = managed_team(db, members, teamId, login)
        if isinstance(team, JSONResponse):
            return team
        if not members.delete_by_name(team.id, memberId):
            return not_found()
    return Response(status_code=204)

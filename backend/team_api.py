import base64
import binascii
import re
from typing import Annotated

from argon2 import PasswordHasher
from argon2.exceptions import InvalidHashError, VerificationError
from fastapi import APIRouter, Request
from fastapi.responses import JSONResponse
from psycopg.errors import UniqueViolation
from pydantic import BaseModel, Field, StrictStr, StringConstraints, field_validator, model_validator

from models.entities import Team, TeamMember
from repositories.postgresql.teams import PostgresTeamMemberRepository, PostgresTeamRepository

router = APIRouter()
Name = Annotated[str, StringConstraints(strict=True, min_length=1, max_length=100)]
hasher = PasswordHasher()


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


def basic_credentials(header: str) -> tuple[str, str] | None:
    scheme, _, encoded = header.partition(" ")
    if scheme.lower() != "basic":
        return None
    try:
        decoded = base64.b64decode(encoded, validate=True).decode("utf-8")
    except (ValueError, UnicodeError, binascii.Error):
        return None
    login, _, digest = decoded.partition(":")
    if not re.fullmatch(r"[a-fA-F0-9]{64}", digest):
        return None
    return login, digest.lower()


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
    credentials = basic_credentials(request.headers.get("authorization", ""))
    unauthorized = JSONResponse(
        {"code": "unauthorized", "message": "Invalid credentials"},
        status_code=401, headers={"WWW-Authenticate": "Basic"},
    )
    if credentials is None:
        return unauthorized
    login, digest = credentials
    db = request.app.state.db
    if db is None:
        return JSONResponse({"code": "unavailable", "message": "Database is not configured"}, status_code=503)
    if not request.app.state.authentication.verify_admin_basic(login, digest):
        for stored_hash in PostgresTeamMemberRepository(db).password_hashes_by_name(login):
            try:
                hasher.verify(stored_hash, digest)
            except (InvalidHashError, VerificationError):
                continue
            return JSONResponse({"code": "forbidden", "message": "Server admin required"}, status_code=403)
        return unauthorized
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

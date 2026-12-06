import hashlib
import secrets
from typing import Annotated

from argon2 import PasswordHasher
from fastapi import APIRouter, Request, Response
from fastapi.responses import JSONResponse
from psycopg.errors import ForeignKeyViolation
from pydantic import BaseModel, StringConstraints

from auth.basic import require_server_admin
from models.entities import Invite
from repositories.postgresql.invites import PostgresInviteRepository
from repositories.postgresql.teams import PostgresTeamMemberRepository, PostgresTeamRepository


router = APIRouter()
hasher = PasswordHasher()


class InvitePassword(BaseModel):
    password: Annotated[str, StringConstraints(strict=True, min_length=8, max_length=64)]


def not_found():
    return JSONResponse({"code": "not_found", "message": "Resource not found"}, status_code=404)


def managed_member(db, members, team_name: str, member_name: str, login: str):
    team = PostgresTeamRepository(db).get_by_name(team_name)
    if team is None:
        return not_found()
    if members.team_admin_member_id(team.id, login) is None:
        return JSONResponse({"code": "forbidden", "message": "Team admin required"}, status_code=403)
    member = members.get_by_team_and_name(team.id, member_name)
    if member is None:
        return not_found()
    return member


@router.post("/api/v1/teams/{teamId}/members/{memberId}/invite", status_code=201)
def issue_invite(teamId: str, memberId: str, request: Request):
    login = require_server_admin(request)
    if isinstance(login, JSONResponse):
        return login
    db = request.app.state.db
    members = PostgresTeamMemberRepository(db)
    try:
        with db.transaction():
            member = managed_member(db, members, teamId, memberId, login)
            if isinstance(member, JSONResponse):
                return member
            token = secrets.token_urlsafe(32)
            digest = hashlib.sha256(token.encode()).hexdigest()
            PostgresInviteRepository(db).create(Invite(member_id=member.id, token_hash=digest))
    except ForeignKeyViolation:
        return not_found()
    return {"token": token}


@router.post("/api/v1/auth/invite/{inviteToken}")
def accept_invite(inviteToken: str, data: InvitePassword, request: Request):
    db = request.app.state.db
    if db is None:
        return JSONResponse({"code": "unavailable", "message": "Database is not configured"}, status_code=503)
    digest = hashlib.sha256(inviteToken.encode()).hexdigest()
    with db.transaction():
        member = PostgresInviteRepository(db).lock_invited_member(digest)
        if member is None:
            return not_found()
        if member["has_password"]:
            return JSONResponse({"code": "password_already_set", "message": "Password already set"}, status_code=400)
        password_digest = hashlib.sha256(data.password.encode()).hexdigest()
        PostgresTeamMemberRepository(db).set_initial_password(member["id"], hasher.hash(password_digest))
    return {"teamName": member["team_name"], "memberName": member["member_name"]}


@router.post("/api/v1/teams/{teamId}/members/{memberId}/password-reset", status_code=204)
def reset_member_password(teamId: str, memberId: str, request: Request) -> Response:
    login = require_server_admin(request)
    if isinstance(login, JSONResponse):
        return login

    db = request.app.state.db
    members = PostgresTeamMemberRepository(db)
    with db.transaction():
        member = managed_member(db, members, teamId, memberId, login)
        if isinstance(member, JSONResponse):
            return member
        if not members.clear_password(member.id):
            return not_found()

    return Response(status_code=204)

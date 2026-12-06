import hashlib
import secrets
from typing import Annotated

from argon2 import PasswordHasher
from fastapi import APIRouter, Request, Response
from fastapi.responses import JSONResponse
from psycopg.errors import ForeignKeyViolation
from pydantic import BaseModel, StringConstraints

from auth.basic import require_server_admin
from auth.team import managed_member, not_found
from models.entities import Invite
from repositories.postgresql.invites import PostgresInviteRepository
from repositories.postgresql.teams import PostgresTeamMemberRepository


router = APIRouter()
hasher = PasswordHasher()


class InvitePassword(BaseModel):
    password: Annotated[str, StringConstraints(strict=True, min_length=8, max_length=64)]


class InviteInfo(BaseModel):
    teamName: str
    memberName: str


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


@router.get("/api/v1/auth/invite/{inviteToken}", response_model=InviteInfo)
def get_invite_info(inviteToken: str, request: Request):
    db = request.app.state.db
    if db is None:
        return JSONResponse({"code": "unavailable", "message": "Database is not configured"}, status_code=503)
    digest = hashlib.sha256(inviteToken.encode()).hexdigest()
    info = PostgresInviteRepository(db).get_invite_info(digest)
    if info is None:
        return not_found()
    return info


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

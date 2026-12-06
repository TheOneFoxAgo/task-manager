from collections.abc import Iterator
from contextlib import contextmanager
from dataclasses import dataclass
from uuid import UUID

from fastapi import Request
from fastapi.responses import JSONResponse

from auth.basic import basic_credentials, password_matches, unauthorized_response
from models.entities import Team
from repositories.postgresql.teams import PostgresTeamMemberRepository, PostgresTeamRepository


@dataclass(frozen=True)
class TeamMemberAccess:
    team_id: UUID
    member_id: UUID
    is_admin: bool


def current_member_ids(request: Request, team_name: str | None = None) -> list[UUID] | JSONResponse:
    """Identify the caller when a request has no team or task in its path."""
    if team_name is not None:
        with team_member_access(request, team_name) as access:
            if isinstance(access, JSONResponse):
                return access
            return [access.member_id]

    credentials = basic_credentials(request.headers.get("authorization", ""))
    if credentials is None:
        return unauthorized_response()
    db = request.app.state.db
    if db is None:
        return JSONResponse({"code": "unavailable", "message": "Database is not configured"}, status_code=503)
    login, digest = credentials
    members = PostgresTeamMemberRepository(db)
    if request.app.state.authentication.verify_admin_basic(login, digest):
        return members.member_ids_by_admin_login(login)
    matches = [
        member_id for member_id, stored_hash in members.member_credentials_by_name(login)
        if password_matches(stored_hash, digest)
    ]
    if not matches:
        return unauthorized_response()
    if len(matches) > 1:
        return JSONResponse(
            {"code": "ambiguous_profile", "message": "Specify teamId to select a member profile"},
            status_code=400,
        )
    return matches


def _resolve_membership(
    team: Team | None,
    members: PostgresTeamMemberRepository,
    login: str,
    digest: str,
    is_server_admin: bool,
    missing_message: str,
) -> TeamMemberAccess | JSONResponse:
    if is_server_admin:
        if team is not None:
            member_id = members.team_admin_member_id(team.id, login)
            if member_id is not None:
                return TeamMemberAccess(team.id, member_id, is_admin=True)
    else:
        member = members.get_by_team_and_name(team.id, login) if team else None
        local_hash = member.password_hash if member else None
        if member and local_hash and password_matches(local_hash, digest):
            return TeamMemberAccess(member.team_id, member.id, is_admin=False)

        # A valid password in another team identifies the caller but grants no access here.
        if not any(
            password_matches(stored_hash, digest)
            for stored_hash in members.password_hashes_by_name(login)
            if stored_hash != local_hash
        ):
            return unauthorized_response()

    if team is None:
        return JSONResponse({"code": "not_found", "message": missing_message}, status_code=404)
    return JSONResponse({"code": "forbidden", "message": "Team membership required"}, status_code=403)


@contextmanager
def team_member_access(
    request: Request, team_name_or_task_id: str | UUID
) -> Iterator[TeamMemberAccess | JSONResponse]:
    """Resolve membership by team name or task UUID in the protected operation's transaction."""
    credentials = basic_credentials(request.headers.get("authorization", ""))
    if credentials is None:
        yield unauthorized_response()
        return

    db = request.app.state.db
    if db is None:
        yield JSONResponse({"code": "unavailable", "message": "Database is not configured"}, status_code=503)
        return

    login, digest = credentials
    is_server_admin = request.app.state.authentication.verify_admin_basic(login, digest)
    with db.transaction():
        teams = PostgresTeamRepository(db)
        if isinstance(team_name_or_task_id, UUID):
            team = teams.get_for_task(team_name_or_task_id)
            missing_message = "Task not found"
        else:
            team = teams.get_by_name(team_name_or_task_id)
            missing_message = "Team not found"
        yield _resolve_membership(
            team, PostgresTeamMemberRepository(db), login, digest, is_server_admin, missing_message
        )

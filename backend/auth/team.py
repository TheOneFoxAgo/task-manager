from fastapi.responses import JSONResponse

from repositories.postgresql.teams import PostgresTeamRepository


def not_found():
    return JSONResponse({"code": "not_found", "message": "Resource not found"}, status_code=404)


def managed_team(db, members, team_name: str, login: str):
    team = PostgresTeamRepository(db).get_by_name(team_name)
    if team is None:
        return not_found()
    if members.team_admin_member_id(team.id, login) is None:
        return JSONResponse({"code": "forbidden", "message": "Team admin required"}, status_code=403)
    return team


def managed_member(db, members, team_name: str, member_name: str, login: str):
    team = managed_team(db, members, team_name, login)
    if isinstance(team, JSONResponse):
        return team
    member = members.get_by_team_and_name(team.id, member_name)
    if member is None:
        return not_found()
    return member

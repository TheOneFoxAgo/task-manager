from typing import Optional
from uuid import UUID

from models.entities import Team, TeamMember
from repositories.interfaces.repositories import TeamMemberRepository, TeamRepository
from repositories.postgresql.connection import PostgresConnection
from repositories.postgresql.postgres import PostgresRepository


class PostgresTeamRepository(PostgresRepository[Team, UUID], TeamRepository):
    def __init__(self, db: PostgresConnection):
        super().__init__(db, "team", Team, "id")

    def get_by_name(self, name: str) -> Optional[Team]:
        with self._db.get_connection() as conn:
            row = conn.execute("SELECT * FROM team WHERE name = %s", (name,)).fetchone()
            return self._to_entity(row) if row is not None else None

    def get_for_task(self, task_id: UUID) -> Optional[Team]:
        with self._db.get_connection() as conn:
            row = conn.execute(
                "SELECT team.* FROM team JOIN task ON task.team_id = team.id WHERE task.id = %s",
                (task_id,),
            ).fetchone()
            return self._to_entity(row) if row is not None else None


class PostgresTeamMemberRepository(PostgresRepository[TeamMember, UUID], TeamMemberRepository):
    def __init__(self, db: PostgresConnection):
        super().__init__(db, "team_member", TeamMember, "id")

    def get_by_team_and_name(self, team_id: UUID, name: str) -> Optional[TeamMember]:
        with self._db.get_connection() as conn:
            row = conn.execute(
                "SELECT * FROM team_member WHERE team_id = %s AND name = %s",
                (team_id, name),
            ).fetchone()
            return self._to_entity(row) if row is not None else None

    def list_by_team(self, team_id: UUID) -> list[TeamMember]:
        with self._db.get_connection() as conn:
            rows = conn.execute(
                "SELECT * FROM team_member WHERE team_id = %s ORDER BY name",
                (team_id,),
            ).fetchall()
            return [self._to_entity(row) for row in rows]

    def lock_task_members(
        self, team_id: UUID, creator_id: UUID, recipient_names: list[str]
    ) -> dict[UUID, str]:
        """Keep the author and recipients stable until the task transaction commits."""
        with self._db.get_connection() as conn:
            rows = conn.execute(
                """
                SELECT id, name FROM team_member
                WHERE team_id = %s AND (id = %s OR name = ANY(%s))
                ORDER BY id FOR SHARE
                """,
                (team_id, creator_id, recipient_names),
            ).fetchall()
            return {row["id"]: row["name"] for row in rows}

    def count_by_team(self, team_id: UUID) -> int:
        with self._db.get_connection() as conn:
            row = conn.execute(
                "SELECT count(*) AS member_count FROM team_member WHERE team_id = %s",
                (team_id,),
            ).fetchone()
            return row["member_count"]

    def clear_password(self, member_id: UUID) -> bool:
        with self._db.get_connection() as conn:
            result = conn.execute(
                "UPDATE team_member SET password_hash = NULL WHERE id = %s",
                (member_id,),
            )
            return result.rowcount > 0

    def password_hashes_by_name(self, name: str) -> list[str]:
        return [stored_hash for _, stored_hash in self.member_credentials_by_name(name)]

    def member_credentials_by_name(self, name: str) -> list[tuple[UUID, str]]:
        with self._db.get_connection() as conn:
            rows = conn.execute(
                "SELECT id, password_hash FROM team_member WHERE name = %s AND password_hash IS NOT NULL",
                (name,),
            ).fetchall()
            return [(row["id"], row["password_hash"]) for row in rows]

    def member_ids_by_admin_login(self, login: str) -> list[UUID]:
        with self._db.get_connection() as conn:
            rows = conn.execute("SELECT id FROM team_member WHERE admin_login = %s", (login,)).fetchall()
            return [row["id"] for row in rows]

    def team_admin_member_id(self, team_id: UUID, login: str) -> Optional[UUID]:
        with self._db.get_connection() as conn:
            row = conn.execute(
                "SELECT id FROM team_member WHERE team_id = %s AND admin_login = %s FOR SHARE",
                (team_id, login),
            ).fetchone()
            return row["id"] if row else None

    def set_initial_password(self, member_id: UUID, password_hash: str) -> bool:
        with self._db.get_connection() as conn:
            return conn.execute(
                "UPDATE team_member SET password_hash = %s WHERE id = %s AND password_hash IS NULL",
                (password_hash, member_id),
            ).rowcount == 1

    def rename_by_name(self, team_id: UUID, old_name: str, new_name: str) -> bool:
        with self._db.get_connection() as conn:
            return conn.execute(
                "UPDATE team_member SET name = %s WHERE team_id = %s AND name = %s",
                (new_name, team_id, old_name),
            ).rowcount == 1

    def delete_by_name(self, team_id: UUID, name: str) -> bool:
        with self._db.get_connection() as conn:
            return conn.execute(
                "DELETE FROM team_member WHERE team_id = %s AND name = %s",
                (team_id, name),
            ).rowcount == 1

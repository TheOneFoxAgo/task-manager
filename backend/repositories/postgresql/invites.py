from typing import Optional
from uuid import UUID

from models.entities import Invite
from repositories.interfaces.repositories import InviteRepository
from repositories.postgresql.connection import PostgresConnection
from repositories.postgresql.postgres import PostgresRepository


class PostgresInviteRepository(PostgresRepository[Invite, UUID], InviteRepository):
    def __init__(self, db: PostgresConnection):
        super().__init__(db, "invite", Invite, "id")

    def get_by_token_hash(self, token_hash: str) -> Optional[Invite]:
        with self._db.get_connection() as conn:
            row = conn.execute(
                "SELECT * FROM invite WHERE token_hash = %s", (token_hash,)
            ).fetchone()
            return self._to_entity(row) if row is not None else None

    def delete_by_member_id(self, member_id: UUID) -> None:
        with self._db.get_connection() as conn:
            conn.execute("DELETE FROM invite WHERE member_id = %s", (member_id,))

    def get_invite_info(self, token_hash: str) -> dict[str, str] | None:
        with self._db.get_connection() as conn:
            return conn.execute(
                """
                SELECT t.name AS "teamName", m.name AS "memberName"
                FROM invite AS i
                JOIN team_member AS m ON m.id = i.member_id
                JOIN team AS t ON t.id = m.team_id
                WHERE i.token_hash = %s
                """,
                (token_hash,),
            ).fetchone()

    def lock_invited_member(self, token_hash: str):
        """Read invitation details and serialize password setup within a transaction."""
        with self._db.get_connection() as conn:
            return conn.execute(
                """
                SELECT m.id, m.name AS member_name, t.name AS team_name,
                       m.password_hash IS NOT NULL AS has_password
                FROM invite AS i
                JOIN team_member AS m ON m.id = i.member_id
                JOIN team AS t ON t.id = m.team_id
                WHERE i.token_hash = %s
                FOR UPDATE OF m FOR SHARE OF i
                """,
                (token_hash,),
            ).fetchone()

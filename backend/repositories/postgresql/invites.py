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

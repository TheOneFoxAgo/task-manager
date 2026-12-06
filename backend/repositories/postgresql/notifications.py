from typing import Any
from uuid import UUID

from models.entities import Notification
from repositories.interfaces.repositories import NotificationRepository
from repositories.postgresql.connection import PostgresConnection
from repositories.postgresql.postgres import PostgresRepository


class PostgresNotificationRepository(
    PostgresRepository[Notification, UUID], NotificationRepository
):
    def __init__(self, db: PostgresConnection):
        super().__init__(db, "notification", Notification, "id")

    def _to_dict(self, entity: Notification) -> dict[str, Any]:
        data = super()._to_dict(entity)
        data["type"] = entity.type.value
        return data

    def create_many(self, notifications: list[Notification]) -> None:
        with self._db.get_connection() as conn, conn.cursor() as cursor:
            cursor.executemany(
                """
                INSERT INTO notification (
                    member_id, team_id, task_id, actor_id, task_title, type, is_read, created_at
                ) VALUES (
                    %(member_id)s, %(team_id)s, %(task_id)s, %(actor_id)s,
                    %(task_title)s, %(type)s, %(is_read)s, %(created_at)s
                )
                """,
                [self._to_dict(item) for item in notifications],
            )

    def list_by_member(
        self, member_id: UUID, limit: int = 50, offset: int = 0
    ) -> list[Notification]:
        with self._db.get_connection() as conn:
            rows = conn.execute(
                """
                SELECT * FROM notification WHERE member_id = %s
                ORDER BY created_at DESC, id DESC LIMIT %s OFFSET %s
                """,
                (member_id, limit, offset),
            ).fetchall()
            return [self._to_entity(row) for row in rows]

    def mark_as_read(self, notification_id: UUID, member_id: UUID) -> bool:
        return self.mark_as_read_for_members(notification_id, [member_id])

    def mark_as_read_for_members(self, notification_id: UUID, member_ids: list[UUID]) -> bool:
        with self._db.get_connection() as conn:
            result = conn.execute(
                "UPDATE notification SET is_read = TRUE WHERE id = %s AND member_id = ANY(%s::uuid[])",
                (notification_id, member_ids),
            )
            return result.rowcount > 0

    def list_details(self, member_ids: list[UUID], limit: int, offset: int) -> list[dict]:
        with self._db.get_connection() as conn:
            return conn.execute(
                """
                SELECT n.id, n.type, n.task_id AS "taskId", n.task_title AS "taskTitle",
                       team.name AS "teamId", actor.name AS "actorId", n.is_read AS "isRead"
                FROM notification AS n
                JOIN team ON team.id = n.team_id
                LEFT JOIN team_member AS actor ON actor.id = n.actor_id AND actor.team_id = n.team_id
                WHERE n.member_id = ANY(%s::uuid[])
                ORDER BY n.created_at DESC, n.id DESC LIMIT %s OFFSET %s
                """,
                (member_ids, limit, offset),
            ).fetchall()

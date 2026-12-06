from datetime import datetime
from typing import Optional
from uuid import UUID

from models.entities import Task, TaskRecipient
from repositories.interfaces.repositories import TaskRecipientRepository, TaskRepository
from repositories.postgresql.connection import PostgresConnection
from repositories.postgresql.postgres import PostgresRepository


TASK_DETAILS_SQL = """
SELECT t.id, team.name AS "teamId", t.title, t.description,
       creator.name AS "creatorId", executor.name AS "executorId",
       t.is_open AS "isOpen", t.updated_at AS "updatedAt",
       ARRAY(
           SELECT m.name FROM task_recipient AS r
           JOIN team_member AS m ON m.id = r.member_id AND m.team_id = t.team_id
           WHERE r.task_id = t.id AND r.team_id = t.team_id
           ORDER BY m.name
       ) AS "assigneeIds"
FROM task AS t
JOIN team ON team.id = t.team_id
JOIN team_member AS creator ON creator.id = t.creator_id AND creator.team_id = t.team_id
LEFT JOIN team_member AS executor ON executor.id = t.executor_id AND executor.team_id = t.team_id
"""


class PostgresTaskRepository(PostgresRepository[Task, UUID], TaskRepository):
    def __init__(self, db: PostgresConnection):
        super().__init__(db, "task", Task, "id")

    def list_by_team(
        self, team_id: UUID, updated_after: Optional[datetime] = None
    ) -> list[Task]:
        query = "SELECT * FROM task WHERE team_id = %s"
        params = (team_id,)
        if updated_after is not None:
            query += " AND updated_at > %s"
            params = (team_id, updated_after)

        with self._db.get_connection() as conn:
            rows = conn.execute(query + " ORDER BY updated_at, id", params).fetchall()
            return [self._to_entity(row) for row in rows]

    def list_team_task_details(self, team_id: UUID, updated_after: datetime | None) -> list[dict]:
        query = TASK_DETAILS_SQL + " WHERE t.team_id = %s"
        params: list[UUID | datetime] = [team_id]
        if updated_after is not None:
            query += " AND t.updated_at > %s"
            params.append(updated_after)

        with self._db.get_connection() as conn:
            return conn.execute(query + " ORDER BY t.updated_at, t.id", params).fetchall()

    def get_task_details(self, team_id: UUID, task_id: UUID) -> dict | None:
        with self._db.get_connection() as conn:
            return conn.execute(
                TASK_DETAILS_SQL + " WHERE t.team_id = %s AND t.id = %s",
                (team_id, task_id),
            ).fetchone()

    def list_completed_details(self, executor_ids: list[UUID], limit: int, offset: int) -> list[dict]:
        with self._db.get_connection() as conn:
            return conn.execute(
                TASK_DETAILS_SQL + """
                    WHERE NOT t.is_open AND executor.id = ANY(%s::uuid[])
                    ORDER BY t.updated_at DESC, t.id DESC LIMIT %s OFFSET %s
                """,
                (executor_ids, limit, offset),
            ).fetchall()

    def delete_by_creator(self, task_id: UUID, creator_id: UUID) -> Optional[Task]:
        with self._db.get_connection() as conn:
            row = conn.execute(
                "DELETE FROM task WHERE id = %s AND creator_id = %s RETURNING *",
                (task_id, creator_id),
            ).fetchone()
            return self._to_entity(row) if row else None

    def list_completed_by_executor(
        self, executor_id: UUID, limit: int = 50, offset: int = 0
    ) -> list[Task]:
        with self._db.get_connection() as conn:
            rows = conn.execute(
                """
                SELECT * FROM task WHERE executor_id = %s AND NOT is_open
                ORDER BY updated_at DESC, id DESC LIMIT %s OFFSET %s
                """,
                (executor_id, limit, offset),
            ).fetchall()
            return [self._to_entity(row) for row in rows]

    def take_task(self, task_id: UUID, executor_id: UUID) -> Optional[Task]:
        with self._db.get_connection() as conn:
            row = conn.execute(
                """
                UPDATE task
                SET executor_id = %s, updated_at = clock_timestamp()
                WHERE id = %s AND is_open AND executor_id IS NULL
                  AND EXISTS (
                      SELECT 1
                      FROM task_recipient AS recipient
                      JOIN team_member AS member ON member.id = recipient.member_id
                      WHERE recipient.task_id = task.id
                        AND recipient.team_id = task.team_id
                        AND member.team_id = task.team_id
                        AND member.id = %s
                  )
                RETURNING task.*
                """,
                (executor_id, task_id, executor_id),
            ).fetchone()
            return self._to_entity(row) if row is not None else None

    def decline_task(self, task_id: UUID, executor_id: UUID) -> Optional[Task]:
        with self._db.get_connection() as conn:
            row = conn.execute(
                """
                UPDATE task
                SET executor_id = NULL, updated_at = clock_timestamp()
                WHERE id = %s AND is_open AND executor_id = %s
                RETURNING *
                """,
                (task_id, executor_id),
            ).fetchone()
            return self._to_entity(row) if row is not None else None

    def complete_task(self, task_id: UUID, executor_id: UUID) -> Optional[Task]:
        with self._db.get_connection() as conn:
            row = conn.execute(
                """
                UPDATE task
                SET is_open = FALSE, updated_at = clock_timestamp()
                WHERE id = %s AND is_open AND executor_id = %s
                RETURNING *
                """,
                (task_id, executor_id),
            ).fetchone()
            return self._to_entity(row) if row is not None else None


class PostgresTaskRecipientRepository(
    PostgresRepository[TaskRecipient, UUID], TaskRecipientRepository
):
    def __init__(self, db: PostgresConnection):
        super().__init__(db, "task_recipient", TaskRecipient, "id")

    def create_many(self, recipients: list[TaskRecipient]) -> None:
        with self._db.get_connection() as conn, conn.cursor() as cursor:
            cursor.executemany(
                "INSERT INTO task_recipient (task_id, team_id, member_id) VALUES (%s, %s, %s)",
                [(item.task_id, item.team_id, item.member_id) for item in recipients],
            )

    def list_by_task(self, task_id: UUID) -> list[TaskRecipient]:
        with self._db.get_connection() as conn:
            rows = conn.execute(
                "SELECT * FROM task_recipient WHERE task_id = %s ORDER BY member_id",
                (task_id,),
            ).fetchall()
            return [self._to_entity(row) for row in rows]

    def is_recipient(self, task_id: UUID, member_id: UUID) -> bool:
        with self._db.get_connection() as conn:
            row = conn.execute(
                """
                SELECT 1 FROM task_recipient
                WHERE task_id = %s AND member_id = %s
                """,
                (task_id, member_id),
            ).fetchone()
            return row is not None

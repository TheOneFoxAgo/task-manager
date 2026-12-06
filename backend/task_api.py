from datetime import datetime
from typing import Annotated
from uuid import UUID

from fastapi import APIRouter, Query, Request, Response
from fastapi.responses import JSONResponse
from pydantic import AwareDatetime, BaseModel, Field, StringConstraints, field_validator

from auth.team_access import TeamMemberAccess, current_member_ids, team_member_access
from models.entities import Notification, NotificationType, Task, TaskRecipient
from repositories.postgresql.connection import PostgresConnection
from repositories.postgresql.notifications import PostgresNotificationRepository
from repositories.postgresql.tasks import PostgresTaskRecipientRepository, PostgresTaskRepository
from repositories.postgresql.teams import PostgresTeamMemberRepository

router = APIRouter()
Name = Annotated[str, StringConstraints(strict=True, min_length=1, max_length=100, pattern=r"^[^\x00]*$")]
Description = Annotated[str, StringConstraints(strict=True, max_length=2000, pattern=r"^[^\x00]*$")]


class TaskCreate(BaseModel):
    teamId: Name
    title: Name
    assigneeIds: Annotated[list[Name], Field(min_length=1)]
    description: Description | None = None

    @field_validator("assigneeIds")
    @classmethod
    def unique_assignees(cls, names: list[str]) -> list[str]:
        if len(names) != len(set(names)):
            raise ValueError("Recipient names must be unique")
        return names


class TaskListRequest(BaseModel):
    updatedAfter: AwareDatetime | None

    @field_validator("updatedAfter", mode="before")
    @classmethod
    def require_datetime_string(cls, value):
        if value is not None and (not isinstance(value, str) or "T" not in value.upper()):
            raise ValueError("updatedAfter must be an ISO date-time string with a timezone or null")
        return value


class TaskResponse(BaseModel):
    id: UUID
    teamId: str
    title: str
    description: str | None
    creatorId: str
    assigneeIds: list[str]
    executorId: str | None
    isOpen: bool
    updatedAt: datetime


def create_task(db: PostgresConnection, access: TeamMemberAccess, data: TaskCreate) -> TaskResponse | JSONResponse:
    members = PostgresTeamMemberRepository(db).lock_task_members(access.team_id, access.member_id, data.assigneeIds)
    if access.member_id not in members:
        return JSONResponse({"code": "forbidden", "message": "Team membership required"}, status_code=403)

    member_ids = {name: member_id for member_id, name in members.items()}
    if any(name not in member_ids for name in data.assigneeIds):
        return JSONResponse(
            {"code": "validation_error", "message": "All recipients must belong to the team"},
            status_code=400,
        )

    task = Task(team_id=access.team_id, creator_id=access.member_id, title=data.title, description=data.description)
    task_id = PostgresTaskRepository(db).create(task)
    recipients = [
        TaskRecipient(task_id=task_id, team_id=task.team_id, member_id=member_ids[name])
        for name in data.assigneeIds
    ]
    PostgresTaskRecipientRepository(db).create_many(recipients)
    PostgresNotificationRepository(db).create_many([
        Notification(
            member_id=recipient.member_id,
            team_id=task.team_id,
            task_id=task_id,
            task_title=task.title,
            actor_id=task.creator_id,
            type=NotificationType.TASK_CREATED,
        )
        for recipient in recipients
    ])
    return TaskResponse(
        id=task_id,
        teamId=data.teamId,
        title=task.title,
        description=task.description,
        creatorId=members[task.creator_id],
        assigneeIds=data.assigneeIds,
        executorId=None,
        isOpen=task.is_open,
        updatedAt=task.updated_at,
    )


@router.post("/api/v1/tasks", status_code=201, response_model=TaskResponse)
def post_task(data: TaskCreate, request: Request):
    with team_member_access(request, data.teamId) as access:
        if isinstance(access, JSONResponse):
            return access
        return create_task(request.app.state.db, access, data)


@router.post("/api/v1/tasks/list", response_model=list[TaskResponse])
def list_tasks(teamId: Name, data: TaskListRequest, request: Request):
    with team_member_access(request, teamId) as access:
        if isinstance(access, JSONResponse):
            return access
        tasks = PostgresTaskRepository(request.app.state.db)
        return tasks.list_team_task_details(access.team_id, data.updatedAfter)


@router.get("/api/v1/tasks/completed", response_model=list[TaskResponse])
def completed_tasks(
    request: Request,
    limit: Annotated[int, Query(ge=1, le=100)] = 50,
    offset: Annotated[int, Query(ge=0)] = 0,
    teamId: Name | None = None,
):
    db = request.app.state.db
    if teamId is not None:
        with team_member_access(request, teamId) as access:
            if isinstance(access, JSONResponse):
                return access
            return PostgresTaskRepository(db).list_completed_details([access.member_id], limit, offset)

    member_ids = current_member_ids(request)
    if isinstance(member_ids, JSONResponse):
        return member_ids
    return PostgresTaskRepository(db).list_completed_details(member_ids, limit, offset)


@router.get("/api/v1/tasks/{taskId}", response_model=TaskResponse)
def get_task(taskId: UUID, request: Request):
    with team_member_access(request, taskId) as access:
        if isinstance(access, JSONResponse):
            return access
        task = PostgresTaskRepository(request.app.state.db).get_task_details(access.team_id, taskId)
        if task is None:
            return JSONResponse({"code": "not_found", "message": "Task not found"}, status_code=404)
        return task


def record_executor_change(
    db: PostgresConnection, task: Task, actor_id: UUID, event: NotificationType
) -> dict:
    PostgresNotificationRepository(db).create(Notification(
        member_id=task.creator_id,
        team_id=task.team_id,
        task_id=task.id,
        task_title=task.title,
        actor_id=actor_id,
        type=event,
    ))
    details = PostgresTaskRepository(db).get_task_details(task.team_id, task.id)
    if details is None:
        raise RuntimeError("Updated task is missing from its team")
    return details


@router.post("/api/v1/tasks/{taskId}/take", response_model=TaskResponse)
def take_task(taskId: UUID, request: Request):
    with team_member_access(request, taskId) as access:
        if isinstance(access, JSONResponse):
            return access
        db = request.app.state.db
        tasks = PostgresTaskRepository(db)
        task = tasks.take_task(taskId, access.member_id)
        if task is not None:
            return record_executor_change(db, task, access.member_id, NotificationType.TASK_TAKEN)
        if tasks.read(taskId) is None:
            return JSONResponse({"code": "not_found", "message": "Task not found"}, status_code=404)
        if not PostgresTaskRecipientRepository(db).is_recipient(taskId, access.member_id):
            return JSONResponse({"code": "forbidden", "message": "Task recipient required"}, status_code=403)
        return JSONResponse({"code": "conflict", "message": "Task is not available"}, status_code=409)


@router.post("/api/v1/tasks/{taskId}/decline", response_model=TaskResponse)
def decline_task(taskId: UUID, request: Request):
    with team_member_access(request, taskId) as access:
        if isinstance(access, JSONResponse):
            return access
        db = request.app.state.db
        tasks = PostgresTaskRepository(db)
        task = tasks.decline_task(taskId, access.member_id)
        if task is not None:
            return record_executor_change(db, task, access.member_id, NotificationType.TASK_DECLINED)
        return executor_change_error(tasks.read(taskId), access.member_id)


def executor_change_error(current: Task | None, member_id: UUID) -> JSONResponse:
    if current is None:
        return JSONResponse({"code": "not_found", "message": "Task not found"}, status_code=404)
    if current.executor_id is not None and current.executor_id != member_id:
        return JSONResponse({"code": "forbidden", "message": "Task executor required"}, status_code=403)
    return JSONResponse({"code": "conflict", "message": "Task is not in progress"}, status_code=409)


@router.post("/api/v1/tasks/{taskId}/complete", response_model=TaskResponse)
def complete_task(taskId: UUID, request: Request):
    with team_member_access(request, taskId) as access:
        if isinstance(access, JSONResponse):
            return access
        db = request.app.state.db
        tasks = PostgresTaskRepository(db)
        task = tasks.complete_task(taskId, access.member_id)
        if task is None:
            return executor_change_error(tasks.read(taskId), access.member_id)
        return record_executor_change(db, task, access.member_id, NotificationType.TASK_COMPLETED)


@router.delete("/api/v1/tasks/{taskId}", status_code=204)
def delete_task(taskId: UUID, request: Request) -> Response:
    with team_member_access(request, taskId) as access:
        if isinstance(access, JSONResponse):
            return access
        db = request.app.state.db
        tasks = PostgresTaskRepository(db)
        task = tasks.delete_by_creator(taskId, access.member_id)
        if task is None:
            if tasks.read(taskId) is None:
                return JSONResponse({"code": "not_found", "message": "Task not found"}, status_code=404)
            return JSONResponse({"code": "forbidden", "message": "Task creator required"}, status_code=403)
        if task.executor_id is not None:
            PostgresNotificationRepository(db).create(Notification(
                member_id=task.executor_id,
                team_id=task.team_id,
                task_title=task.title,
                actor_id=task.creator_id,
                type=NotificationType.TASK_DELETED,
            ))
        return Response(status_code=204)

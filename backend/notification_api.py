from typing import Annotated
from uuid import UUID

from fastapi import APIRouter, Query, Request, Response
from fastapi.responses import JSONResponse
from pydantic import BaseModel, StringConstraints

from auth.team_access import current_member_ids
from models.entities import NotificationType
from repositories.postgresql.notifications import PostgresNotificationRepository

router = APIRouter(prefix="/api/v1/notifications")
TeamName = Annotated[str, StringConstraints(min_length=1, max_length=100, pattern=r"^[^\x00]*$")]


class NotificationResponse(BaseModel):
    id: UUID
    type: NotificationType
    taskId: UUID | None
    taskTitle: str
    teamId: str
    actorId: str | None
    isRead: bool


@router.get("", response_model=list[NotificationResponse])
def list_notifications(
    request: Request,
    limit: Annotated[int, Query(ge=1, le=100)] = 50,
    offset: Annotated[int, Query(ge=0)] = 0,
    teamId: TeamName | None = None,
):
    member_ids = current_member_ids(request, teamId)
    if isinstance(member_ids, JSONResponse):
        return member_ids
    notifications = PostgresNotificationRepository(request.app.state.db)
    return notifications.list_details(member_ids, limit, offset)


@router.post("/{notificationId}/read", status_code=204)
def mark_notification_read(notificationId: UUID, request: Request, teamId: TeamName | None = None) -> Response:
    member_ids = current_member_ids(request, teamId)
    if isinstance(member_ids, JSONResponse):
        return member_ids
    notifications = PostgresNotificationRepository(request.app.state.db)
    if not notifications.mark_as_read_for_members(notificationId, member_ids):
        return JSONResponse({"code": "not_found", "message": "Notification not found"}, status_code=404)
    return Response(status_code=204)

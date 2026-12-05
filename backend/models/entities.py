from dataclasses import dataclass, field
from datetime import datetime, timezone
from enum import Enum
from typing import Optional
from uuid import UUID, uuid4


class NotificationType(str, Enum):
    TASK_CREATED = "task_created"
    TASK_TAKEN = "task_taken"
    TASK_COMPLETED = "task_completed"
    TASK_DECLINED = "task_declined"
    TASK_DELETED = "task_deleted"


@dataclass
class Team:
    name: str
    description: Optional[str] = None
    id: UUID = field(default_factory=uuid4)


@dataclass
class TeamMember:
    team_id: UUID
    name: str
    password_hash: Optional[str] = None
    admin_login: Optional[str] = None
    id: UUID = field(default_factory=uuid4)


@dataclass
class Task:
    team_id: UUID
    creator_id: UUID
    title: str
    description: Optional[str] = None
    executor_id: Optional[UUID] = None
    is_open: bool = True
    created_at: datetime = field(default_factory=lambda: datetime.now(timezone.utc))
    updated_at: datetime = field(default_factory=lambda: datetime.now(timezone.utc))
    id: UUID = field(default_factory=uuid4)


@dataclass
class TaskRecipient:
    task_id: UUID
    team_id: UUID
    member_id: UUID
    id: UUID = field(default_factory=uuid4)


@dataclass
class Invite:
    member_id: UUID
    token_hash: str
    id: UUID = field(default_factory=uuid4)


@dataclass
class Notification:
    member_id: UUID
    team_id: UUID
    task_title: str
    type: NotificationType
    task_id: Optional[UUID] = None
    actor_id: Optional[UUID] = None
    is_read: bool = False
    created_at: datetime = field(default_factory=lambda: datetime.now(timezone.utc))
    id: UUID = field(default_factory=uuid4)

    def __post_init__(self) -> None:
        # При чтении из БД psycopg вернёт str приводим к NotificationType
        if isinstance(self.type, str) and not isinstance(self.type, NotificationType):
            self.type = NotificationType(self.type)

from abc import ABC, abstractmethod
from datetime import datetime
from typing import List, Optional
from uuid import UUID

from models.entities import (
    Invite,
    Notification,
    Task,
    TaskRecipient,
    Team,
    TeamMember,
)
from repositories.base.repository import Repository


class TeamRepository(Repository[Team, UUID], ABC):
    @abstractmethod
    def get_by_name(self, name: str) -> Optional[Team]:
        """Поиск команды по уникальному названию (в API используется как teamId)."""
        raise NotImplementedError


class TeamMemberRepository(Repository[TeamMember, UUID], ABC):
    @abstractmethod
    def get_by_team_and_name(self, team_id: UUID, name: str) -> Optional[TeamMember]:
        """Поиск участника внутри команды по имени (в API используется как memberId)."""
        raise NotImplementedError

    @abstractmethod
    def list_by_team(self, team_id: UUID) -> List[TeamMember]:
        """Получение всего состава участников команды."""
        raise NotImplementedError

    @abstractmethod
    def count_by_team(self, team_id: UUID) -> int:
        """Количество участников в команде (для поля membersCount в ответе API)."""
        raise NotImplementedError

    @abstractmethod
    def clear_password(self, member_id: UUID) -> bool:
        """Обнуление password_hash при сбросе пароля (POST .../password-reset)."""
        raise NotImplementedError


class InviteRepository(Repository[Invite, UUID], ABC):
    @abstractmethod
    def get_by_token_hash(self, token_hash: str) -> Optional[Invite]:
        """Поиск активного приглашения по хэшу токена (POST /auth/invite/{inviteToken})."""
        raise NotImplementedError

    @abstractmethod
    def delete_by_member_id(self, member_id: UUID) -> None:
        """Удаление всех приглашений участника при явном отзыве."""
        raise NotImplementedError


class TaskRepository(Repository[Task, UUID], ABC):
    @abstractmethod
    def list_by_team(
        self, team_id: UUID, updated_after: Optional[datetime] = None
    ) -> List[Task]:
        """Список задач команды. При наличии updated_after фильтр: updated_at > updated_after."""
        raise NotImplementedError

    @abstractmethod
    def list_completed_by_executor(
        self, executor_id: UUID, limit: int = 50, offset: int = 0
    ) -> List[Task]:
        """Список завершённых задач (is_open=False) текущего исполнителя с пагинацией."""
        raise NotImplementedError

    @abstractmethod
    def take_task(self, task_id: UUID, executor_id: UUID) -> Optional[Task]:
        """Получатель атомарно берёт открытую задачу без исполнителя.
        Обновляет updated_at и возвращает задачу. Если ни одна строка не изменена, возвращает None."""
        raise NotImplementedError

    @abstractmethod
    def decline_task(self, task_id: UUID, executor_id: UUID) -> Optional[Task]:
        """Атомарный отказ от задачи (is_open=True AND executor_id = текущему).
        Обновляет updated_at и возвращает задачу. Если ни одна строка не изменена, возвращает None."""
        raise NotImplementedError

    @abstractmethod
    def complete_task(self, task_id: UUID, executor_id: UUID) -> Optional[Task]:
        """Атомарное завершение задачи (is_open=True AND executor_id = текущему).
        Обновляет updated_at и возвращает задачу. Если ни одна строка не изменена, возвращает None."""
        raise NotImplementedError


class TaskRecipientRepository(Repository[TaskRecipient, UUID], ABC):
    @abstractmethod
    def create_many(self, recipients: List[TaskRecipient]) -> None:
        """Массовое добавление получателей при создании задачи (POST /tasks)."""
        raise NotImplementedError

    @abstractmethod
    def list_by_task(self, task_id: UUID) -> List[TaskRecipient]:
        """Список получателей конкретной задачи."""
        raise NotImplementedError

    @abstractmethod
    def is_recipient(self, task_id: UUID, member_id: UUID) -> bool:
        """Проверка, входит ли участник в список получателей задачи."""
        raise NotImplementedError


class NotificationRepository(Repository[Notification, UUID], ABC):
    @abstractmethod
    def create_many(self, notifications: List[Notification]) -> None:
        """Массовая запись уведомлений (например, всем получателям при создании задачи)."""
        raise NotImplementedError

    @abstractmethod
    def list_by_member(
        self, member_id: UUID, limit: int = 50, offset: int = 0
    ) -> List[Notification]:
        """Получение уведомлений участника (сортировка от новых к старым, пагинация)."""
        raise NotImplementedError

    @abstractmethod
    def mark_as_read(self, notification_id: UUID, member_id: UUID) -> bool:
        """Отметка уведомления прочитанным (POST /notifications/{id}/read)."""
        raise NotImplementedError

from abc import ABC, abstractmethod
from contextlib import AbstractContextManager


class TransactionManager(ABC):
    @abstractmethod
    def transaction(self) -> AbstractContextManager[None]:
        """Открывает транзакцию для всех операций репозиториев внутри контекста."""
        raise NotImplementedError

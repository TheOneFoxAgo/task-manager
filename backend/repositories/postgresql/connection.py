import psycopg
from psycopg.rows import dict_row
from contextlib import contextmanager
from contextvars import ContextVar
from typing import Iterator, Optional
from psycopg_pool import ConnectionPool

from repositories.interfaces.transaction import TransactionManager


class PostgresConnection(TransactionManager):
    def __init__(self, dsn: str, min_size: int = 1, max_size: int = 10):
        self._pool = ConnectionPool(
            conninfo=dsn,
            min_size=min_size,
            max_size=max_size,
            kwargs={"row_factory": dict_row},
            open=True
        )
        self._tx_conn: ContextVar[Optional[psycopg.Connection]] = ContextVar(
            "tx_conn", default=None
        )
    @contextmanager
    def transaction(self) -> Iterator[None]:
        if self._tx_conn.get() is not None:
            yield
            return
        with self._pool.connection() as conn:
            token = self._tx_conn.set(conn)
            try:
                with conn.transaction():
                    yield
            finally:
                self._tx_conn.reset(token)
    @contextmanager
    def get_connection(self) -> Iterator[psycopg.Connection]:
        active_conn = self._tx_conn.get()
        if active_conn is not None:
            yield active_conn
            return
        with self._pool.connection() as conn:
            yield conn
    def close(self) -> None:
        self._pool.close()

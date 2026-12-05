import json
import logging
from pathlib import Path

from argon2 import PasswordHasher
from argon2.exceptions import InvalidHashError, VerificationError


logger = logging.getLogger(__name__)


class AdminAuthHandler:
    def __init__(self, config_path: Path):
        self._config_path = config_path
        self._hasher = PasswordHasher()

    def verify(self, login: str, password_sha256: str) -> bool:
        try:
            with self._config_path.open(encoding="utf-8") as config_file:
                config = json.load(config_file)
        except (OSError, UnicodeError, ValueError):
            logger.warning("Unable to read administrator configuration")
            return False

        admins = config.get("admins") if isinstance(config, dict) else None
        if not isinstance(admins, list):
            logger.warning("Invalid administrator configuration")
            return False

        for admin in admins:
            if not isinstance(admin, dict) or admin.get("login") != login:
                continue
            password_hash = admin.get("password_hash")
            if not isinstance(password_hash, str) or not password_hash.startswith("$argon2id$"):
                return False
            try:
                return self._hasher.verify(password_hash, password_sha256)
            except (InvalidHashError, VerificationError):
                return False
        return False

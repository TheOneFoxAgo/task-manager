import hashlib
import re
from pathlib import Path

from auth.auth_admin import AdminAuthHandler


DEFAULT_CONFIG_PATH = Path(__file__).resolve().parents[1] / "config.json"


class AuthenticationService:
    def __init__(self, config_path: str | Path = DEFAULT_CONFIG_PATH):
        self._admin_handler = AdminAuthHandler(Path(config_path))

    def login_admin(self, login: str, password: str) -> bool:
        if not 8 <= len(password) <= 64:
            return False
        try:
            digest = hashlib.sha256(password.encode("utf-8")).hexdigest()
        except UnicodeEncodeError:
            return False
        return self.verify_admin_basic(login, digest)

    def verify_admin_basic(self, login: str, password_sha256: str) -> bool:
        if re.fullmatch(r"[0-9a-fA-F]{64}", password_sha256) is None:
            return False
        return self._admin_handler.verify(login, password_sha256.lower())

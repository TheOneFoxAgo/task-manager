import base64
import binascii
import re

from argon2 import PasswordHasher
from argon2.exceptions import InvalidHashError, VerificationError
from fastapi import Request
from fastapi.responses import JSONResponse

from repositories.postgresql.teams import PostgresTeamMemberRepository

hasher = PasswordHasher()


def basic_credentials(header: str) -> tuple[str, str] | None:
    scheme, _, encoded = header.partition(" ")
    if scheme.lower() != "basic":
        return None
    try:
        decoded = base64.b64decode(encoded, validate=True).decode("utf-8")
    except (ValueError, UnicodeError, binascii.Error):
        return None
    login, _, digest = decoded.partition(":")
    if not re.fullmatch(r"[a-fA-F0-9]{64}", digest):
        return None
    return login, digest.lower()


def password_matches(stored_hash: str, digest: str) -> bool:
    try:
        return hasher.verify(stored_hash, digest)
    except (InvalidHashError, VerificationError):
        return False


def unauthorized_response() -> JSONResponse:
    return JSONResponse(
        {"code": "unauthorized", "message": "Invalid credentials"},
        status_code=401, headers={"WWW-Authenticate": "Basic"},
    )


def require_server_admin(request: Request) -> str | JSONResponse:
    credentials = basic_credentials(request.headers.get("authorization", ""))
    if credentials is None:
        return unauthorized_response()
    login, digest = credentials
    db = request.app.state.db
    if db is None:
        return JSONResponse({"code": "unavailable", "message": "Database is not configured"}, status_code=503)
    if not request.app.state.authentication.verify_admin_basic(login, digest):
        for stored_hash in PostgresTeamMemberRepository(db).password_hashes_by_name(login):
            if password_matches(stored_hash, digest):
                return JSONResponse({"code": "forbidden", "message": "Server admin required"}, status_code=403)
        return unauthorized_response()
    return login

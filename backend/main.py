import os
from pathlib import Path
from typing import Annotated

from fastapi import FastAPI, Request, Response
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from pydantic import BaseModel, StrictStr, StringConstraints

from auth.service import DEFAULT_CONFIG_PATH, AuthenticationService


class AdminLoginRequest(BaseModel):
    login: StrictStr
    password: Annotated[str, StringConstraints(strict=True, min_length=8, max_length=64)]


def create_app(config_path: str | Path = DEFAULT_CONFIG_PATH) -> FastAPI:
    app = FastAPI(title="Task Manager API", openapi_url=None)
    authentication = AuthenticationService(config_path)

    @app.exception_handler(RequestValidationError)
    async def validation_error(_request: Request, error: RequestValidationError) -> JSONResponse:
        details = [
            {"field": ".".join(map(str, item["loc"][1:])) or "body", "message": item["msg"]}
            for item in error.errors()
        ]
        return JSONResponse(
            status_code=400,
            content={"code": "validation_error", "message": "Invalid request", "details": details},
        )

    @app.post("/api/v1/auth/admin/login")
    def admin_login(credentials: AdminLoginRequest) -> Response:
        if not authentication.login_admin(credentials.login, credentials.password):
            return JSONResponse(
                status_code=401,
                content={"code": "unauthorized", "message": "Invalid credentials"},
            )
        return Response(status_code=200)

    return app


app = create_app(os.environ.get("TASK_MANAGER_ADMIN_CONFIG", DEFAULT_CONFIG_PATH))

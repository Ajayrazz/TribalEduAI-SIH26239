"""Service-token authentication for calls from the core API (R§7.7)."""

import hmac

from fastapi import Depends, Header, HTTPException, status

from app.config import Settings, get_settings


def require_service_token(
    x_service_token: str | None = Header(default=None),
    settings: Settings = Depends(get_settings),
) -> None:
    expected = settings.ai_service_token.get_secret_value().encode()
    if x_service_token is None or not hmac.compare_digest(expected, x_service_token.encode()):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "UNAUTHENTICATED", "message": "Missing or invalid service token."},
        )

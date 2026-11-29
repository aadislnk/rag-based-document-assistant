
import os
import secrets

from fastapi import Header, HTTPException, status


def verify_api_key(
    x_api_key: str | None = Header(default=None, alias="X-API-Key"),
):
    expected_api_key = os.getenv("ASKMYDOCS_AI_API_KEY")

    if not expected_api_key:
        raise RuntimeError("AI service API key is not configured.")

    if not x_api_key or not secrets.compare_digest(
        x_api_key,
        expected_api_key,
    ):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid or missing API key.",
        )

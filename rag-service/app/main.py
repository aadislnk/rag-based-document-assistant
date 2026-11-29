
from contextlib import asynccontextmanager

from fastapi import FastAPI

from app.embeddings.encoder import get_embedding_model

from app.api.routes import router

import os
from pathlib import Path

from dotenv import load_dotenv
load_dotenv(Path(__file__).resolve().parent.parent / ".env")


@asynccontextmanager
async def lifespan(app: FastAPI):
    """
    Application startup and shutdown lifecycle.
    """

    print("Loading embedding model...")

    get_embedding_model()

    print("Embedding model loaded successfully.")

    yield

    print("Shutting down AskMyDocs AI service.")


app = FastAPI(
    title="AskMyDocs AI Service",
    description="PDF processing and text embedding service for AskMyDocs.",
    version="1.0.0",
    lifespan=lifespan,
)

app.include_router(router)

@app.get("/health")
def health_check():
    return {
        "status": "UP",
        "service": "askmydocs-ai-service"
    }

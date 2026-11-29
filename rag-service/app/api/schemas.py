
from pydantic import BaseModel


class ChunkResponse(BaseModel):
    page_number: int
    text: str
    embedding: list[float]


class ProcessPdfResponse(BaseModel):
    total_pages: int
    chunk_count: int
    chunks: list[ChunkResponse]

from pydantic import BaseModel, Field


class EmbedTextsRequest(BaseModel):
    texts: list[str] = Field(min_length=1, max_length=100)


class EmbedTextsResponse(BaseModel):
    count: int
    dimensions: int
    embeddings: list[list[float]]
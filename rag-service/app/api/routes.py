
import os
import tempfile
from pathlib import Path

import pymupdf
from fastapi import (
    APIRouter,
    Depends,
    File,
    HTTPException,
    UploadFile,
)

from app.api.dependencies import verify_api_key
from app.api.schemas import (
    ChunkResponse,
    ProcessPdfResponse,
    EmbedTextsRequest,
    EmbedTextsResponse,
)
from app.chunking.splitter import split_pages_into_chunks
from app.embeddings.encoder import embed_chunks, embed_texts
from app.pdf.extractor import extract_pdf_text


router = APIRouter(
    prefix="/api/ai",
    tags=["AI Processing"],
    dependencies=[Depends(verify_api_key)],
)

MAX_UPLOAD_SIZE_MB = 20
MAX_UPLOAD_SIZE_BYTES = MAX_UPLOAD_SIZE_MB * 1024 * 1024


@router.post(
    "/process-pdf",
    response_model=ProcessPdfResponse,
)
async def process_pdf(file: UploadFile = File(...)):

    # 1. Validate filename.
    if not file.filename or not file.filename.lower().endswith(".pdf"):
        raise HTTPException(
            status_code=400,
            detail="Only PDF files are allowed.",
        )

    temp_path = None

    try:
        # 2. Read uploaded bytes and enforce size limit.
        pdf_bytes = await file.read(MAX_UPLOAD_SIZE_BYTES + 1)

        if not pdf_bytes:
            raise HTTPException(
                status_code=400,
                detail="Uploaded PDF is empty.",
            )

        if len(pdf_bytes) > MAX_UPLOAD_SIZE_BYTES:
            raise HTTPException(
                status_code=413,
                detail=f"PDF exceeds the {MAX_UPLOAD_SIZE_MB} MB limit.",
            )

        # 3. Validate PDF signature.
        if not pdf_bytes.startswith(b"%PDF-"):
            raise HTTPException(
                status_code=400,
                detail="Uploaded file is not a valid PDF.",
            )

        # 4. Save temporarily for PyMuPDF processing.
        with tempfile.NamedTemporaryFile(
            suffix=".pdf",
            delete=False,
        ) as temp_file:
            temp_file.write(pdf_bytes)
            temp_path = Path(temp_file.name)

        # 5. Get total number of PDF pages.
        with pymupdf.open(temp_path) as pdf:
            total_pages = pdf.page_count

        # 6. Extract text page by page.
        pages = extract_pdf_text(temp_path)

        if not pages:
            raise HTTPException(
                status_code=422,
                detail="No extractable text found in the PDF.",
            )

        # 7. Split extracted text into chunks.
        chunks = split_pages_into_chunks(pages)

        if not chunks:
            raise HTTPException(
                status_code=422,
                detail="No text chunks could be generated.",
            )

        # 8. Generate chunk embeddings.
        embeddings = embed_chunks(chunks)

        # 9. Build structured response.
        chunk_responses = [
            ChunkResponse(
                page_number=chunk.metadata["page_number"],
                text=chunk.page_content,
                embedding=embedding,
            )
            for chunk, embedding in zip(chunks, embeddings)
        ]

        return ProcessPdfResponse(
            total_pages=total_pages,
            chunk_count=len(chunk_responses),
            chunks=chunk_responses,
        )

    except HTTPException:
        raise

    except Exception as exc:
        print(f"PDF processing failed: {exc}")

        raise HTTPException(
            status_code=422,
            detail="PDF processing failed.",
        ) from exc

    finally:
        # 10. Always remove the temporary PDF.
        if temp_path is not None:
            try:
                os.unlink(temp_path)
            except OSError:
                pass

        await file.close()


@router.post(
    "/embed-texts",
    response_model=EmbedTextsResponse,
)
def generate_text_embeddings(
    request: EmbedTextsRequest,
):
    # 1. Reject empty or whitespace-only text.
    if any(not text.strip() for text in request.texts):
        raise HTTPException(
            status_code=400,
            detail="Texts cannot be empty.",
        )

    try:
        # 2. Generate normalized embeddings.
        embeddings = embed_texts(request.texts)

        # 3. Return embedding information.
        return EmbedTextsResponse(
            count=len(embeddings),
            dimensions=384,
            embeddings=embeddings,
        )

    except Exception as exc:
        print(f"Text embedding generation failed: {exc}")

        raise HTTPException(
            status_code=500,
            detail="Could not generate text embeddings.",
        ) from exc

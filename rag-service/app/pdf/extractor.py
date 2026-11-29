
from dataclasses import dataclass
from pathlib import Path

import pymupdf


@dataclass
class PageText:
    page_number: int
    text: str


def extract_pdf_text(pdf_path: str | Path) -> list[PageText]:
    """
    Extract text from a PDF page by page.

    Preserves original 1-based page numbers and skips
    pages that contain no extractable text.
    """

    extracted_pages: list[PageText] = []

    with pymupdf.open(pdf_path) as pdf:
        for page_number, page in enumerate(pdf, start=1):
            text = page.get_text("text").strip()

            if not text:
                continue

            extracted_pages.append(
                PageText(
                    page_number=page_number,
                    text=text
                )
            )

    return extracted_pages

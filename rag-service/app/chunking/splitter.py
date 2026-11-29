
from langchain_core.documents import Document
from langchain_text_splitters import RecursiveCharacterTextSplitter

from app.pdf.extractor import PageText


def split_pages_into_chunks(
    pages: list[PageText],
    chunk_size: int = 800,
    chunk_overlap: int = 120,
) -> list[Document]:
    """
    Split extracted PDF pages into smaller chunks.

    Each chunk retains its original PDF page number
    as metadata for source citations.
    """

    splitter = RecursiveCharacterTextSplitter(
        chunk_size=chunk_size,
        chunk_overlap=chunk_overlap,
    )

    documents = [
        Document(
            page_content=page.text,
            metadata={"page_number": page.page_number},
        )
        for page in pages
    ]

    return splitter.split_documents(documents)

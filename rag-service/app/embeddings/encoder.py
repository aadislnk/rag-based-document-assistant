
from sentence_transformers import SentenceTransformer
from langchain_core.documents import Document


MODEL_NAME = "sentence-transformers/all-MiniLM-L6-v2"

# Model instance, initially not loaded.
_model: SentenceTransformer | None = None


def get_embedding_model() -> SentenceTransformer:
    """
    Load the embedding model once and reuse it.
    """

    global _model

    if _model is None:
        _model = SentenceTransformer(MODEL_NAME)

    return _model


def embed_texts(texts: list[str]) -> list[list[float]]:
    """
    Generate normalized 384-dimensional embeddings
    for a list of text strings.

    This function supports both document text and
    user query text.
    """

    if not texts:
        return []

    model = get_embedding_model()

    embeddings = model.encode(
        texts,
        convert_to_numpy=True,
        normalize_embeddings=True,
        show_progress_bar=False,
    )

    return embeddings.tolist()


def embed_chunks(chunks: list[Document]) -> list[list[float]]:
    """
    Generate one embedding per LangChain Document chunk.
    """

    if not chunks:
        return []

    texts = [chunk.page_content for chunk in chunks]

    return embed_texts(texts)

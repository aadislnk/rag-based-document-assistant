package com.askmydocs.dto.rag;

import java.util.List;
import java.util.UUID;

public record RagContext(
        String question,
        List<Chunk> chunks
) {
    public RagContext {
        chunks = List.copyOf(chunks);
    }

    public boolean hasRelevantChunks() {
        return !chunks.isEmpty();
    }

    public record Chunk(
            UUID chunkId,
            UUID documentId,
            String originalFilename,
            Integer pageNumber,
            String content
    ) {
    }
}

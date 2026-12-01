package com.askmydocs.dto.retrieval;

import java.util.UUID;

public record ChunkSearchResult(
        UUID chunkId,
        UUID documentId,
        String content,
        Integer pageNumber,
        String originalFilename,
        double cosineDistance
) {
}

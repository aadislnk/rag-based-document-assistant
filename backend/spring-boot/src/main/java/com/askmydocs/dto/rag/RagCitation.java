package com.askmydocs.dto.rag;

import java.util.UUID;

public record RagCitation(
        UUID chunkId,
        UUID documentId,
        String originalFilename,
        Integer pageNumber
) {
}

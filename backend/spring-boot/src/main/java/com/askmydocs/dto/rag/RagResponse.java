package com.askmydocs.dto.rag;

import java.util.List;
import java.util.UUID;

public record RagResponse(
        String question,
        boolean answerable,
        String answer,
        boolean hasRelevantContext,
        List<RagCitation> citations,
        UUID conversationId
) {
    public RagResponse {
        citations = List.copyOf(citations);
    }

    public RagResponse(
            String question,
            boolean answerable,
            String answer,
            boolean hasRelevantContext,
            List<RagCitation> citations
    ) {
        this(question, answerable, answer, hasRelevantContext, citations, null);
    }

    public RagResponse withConversationId(UUID id) {
        return new RagResponse(
                question,
                answerable,
                answer,
                hasRelevantContext,
                citations,
                id
        );
    }
}

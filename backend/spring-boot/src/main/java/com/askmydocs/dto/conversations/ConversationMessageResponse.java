package com.askmydocs.dto.conversations;

import com.askmydocs.dto.rag.RagCitation;
import com.askmydocs.enums.ConversationMessageRole;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ConversationMessageResponse(
        UUID id,
        ConversationMessageRole role,
        String content,
        Boolean answerable,
        LocalDateTime createdAt,
        List<RagCitation> citations
) {
    public ConversationMessageResponse {
        citations = List.copyOf(citations);
    }
}

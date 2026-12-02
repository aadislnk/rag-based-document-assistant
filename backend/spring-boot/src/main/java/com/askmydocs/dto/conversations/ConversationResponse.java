package com.askmydocs.dto.conversations;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ConversationResponse(
        UUID id,
        String title,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<ConversationMessageResponse> messages
) {
    public ConversationResponse {
        messages = List.copyOf(messages);
    }
}

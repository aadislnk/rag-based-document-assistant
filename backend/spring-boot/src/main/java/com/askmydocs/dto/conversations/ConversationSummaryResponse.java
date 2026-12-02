package com.askmydocs.dto.conversations;

import com.askmydocs.entity.Conversation;

import java.time.LocalDateTime;
import java.util.UUID;

public record ConversationSummaryResponse(
        UUID id,
        String title,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static ConversationSummaryResponse from(
            Conversation conversation
    ) {
        return new ConversationSummaryResponse(
                conversation.getId(),
                conversation.getTitle(),
                conversation.getCreatedAt(),
                conversation.getUpdatedAt()
        );
    }
}

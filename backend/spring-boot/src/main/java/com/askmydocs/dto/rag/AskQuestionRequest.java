package com.askmydocs.dto.rag;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record AskQuestionRequest(
        @NotBlank(message = "Question is required")
        @Size(max = 2000, message = "Question cannot exceed 2000 characters")
        String question,
        List<UUID> documentIds,
        UUID conversationId
) {
}

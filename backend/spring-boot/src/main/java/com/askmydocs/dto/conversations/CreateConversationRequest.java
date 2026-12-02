package com.askmydocs.dto.conversations;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateConversationRequest(
        @Pattern(
                regexp = ".*\\S.*",
                message = "Title cannot be blank"
        )
        @Size(max = 255, message = "Title cannot exceed 255 characters")
        String title
) {
}

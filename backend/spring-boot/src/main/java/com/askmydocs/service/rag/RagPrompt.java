package com.askmydocs.service.rag;

public record RagPrompt(
        String systemInstruction,
        String userContent
) {
}

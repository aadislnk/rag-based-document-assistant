package com.askmydocs.dto.llm;

import java.util.List;

public record LlmResponse(
        boolean answerable,
        String answer,
        List<String> sourceChunkIds
) {
    public LlmResponse {
        sourceChunkIds = List.copyOf(sourceChunkIds);
    }
}

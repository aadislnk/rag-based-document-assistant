package com.askmydocs.service.llm;

import com.askmydocs.dto.llm.LlmResponse;

public interface LlmClient {

    LlmResponse generate(String systemInstruction, String userContent);
}

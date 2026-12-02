package com.askmydocs.service.llm;

import com.askmydocs.dto.llm.LlmResponse;
import com.askmydocs.exceptions.LlmException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.genai.Client;
import com.google.genai.errors.ApiException;
import com.google.genai.errors.GenAiIOException;
import com.google.genai.types.Content;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.HttpOptions;
import com.google.genai.types.HttpRetryOptions;
import com.google.genai.types.Part;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.InterruptedIOException;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.Optional;

import static com.askmydocs.exceptions.LlmException.Failure;

@Service
public class GeminiLlmClient implements LlmClient {

    private static final int REQUEST_TIMEOUT_MILLIS = 60_000;
    private static final int MAX_ATTEMPTS = 3;

    private final Optional<Client> client;
    private final String model;
    private final ObjectMapper objectMapper;

    public GeminiLlmClient(
            @Value("${app.llm.gemini.api-key:}") String apiKey,
            @Value("${app.llm.model:gemini-3.5-flash-lite}") String model,
            ObjectMapper objectMapper
    ) {
        if (model == null || model.isBlank()) {
            throw new IllegalStateException(
                    "The LLM model configuration cannot be empty."
            );
        }

        this.model = model;
        this.objectMapper = objectMapper;
        this.client = apiKey == null || apiKey.isBlank()
                ? Optional.empty()
                : Optional.of(createClient(apiKey));
    }

    @Override
    public LlmResponse generate(String systemInstruction, String userContent) {
        Client geminiClient = client.orElseThrow(() -> new LlmException(
                Failure.NOT_CONFIGURED,
                "The Gemini API key is not configured."
        ));

        GenerateContentResponse response;
        try {
            GenerateContentConfig config = GenerateContentConfig.builder()
                    .systemInstruction(Content.fromParts(
                            Part.fromText(systemInstruction)
                    ))
                    .responseMimeType("application/json")
                    .build();
            response = geminiClient.models.generateContent(
                    model,
                    userContent,
                    config
            );
        } catch (ApiException exception) {
            if (exception.code() == 429) {
                throw new LlmException(
                        Failure.RATE_LIMITED,
                        "The LLM provider is rate limited. Try again later.",
                        exception
                );
            }
            if (exception.code() == 408 || exception.code() == 504) {
                throw new LlmException(
                        Failure.TIMEOUT,
                        "The LLM provider request timed out.",
                        exception
                );
            }

            throw new LlmException(
                    Failure.PROVIDER_FAILURE,
                    "The LLM provider request failed.",
                    exception
            );
        } catch (GenAiIOException exception) {
            if (isTimeout(exception)) {
                throw new LlmException(
                        Failure.TIMEOUT,
                        "The LLM provider request timed out.",
                        exception
                );
            }

            throw new LlmException(
                    Failure.PROVIDER_FAILURE,
                    "The LLM provider request failed.",
                    exception
            );
        }

        String modelOutput = response == null ? null : response.text();
        return parseResponse(modelOutput);
    }

    @PreDestroy
    public void close() {
        client.ifPresent(Client::close);
    }

    LlmResponse parseResponse(String modelOutput) {
        if (modelOutput == null || modelOutput.isBlank()) {
            throw new LlmException(
                    Failure.EMPTY_RESPONSE,
                    "The LLM provider returned an empty response."
            );
        }

        try {
            JsonNode response = objectMapper.readerFor(JsonNode.class)
                    .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .readValue(modelOutput);
            if (response == null || !response.isObject() ||
                    response.size() != 3) {
                throw invalidResponse();
            }

            JsonNode answerable = response.get("answerable");
            JsonNode answer = response.get("answer");
            JsonNode sourceChunkIds = response.get("sourceChunkIds");
            if (answerable == null ||
                    !answerable.isBoolean() ||
                    answer == null ||
                    !answer.isTextual() ||
                    answer.asText().isBlank() ||
                    sourceChunkIds == null ||
                    !sourceChunkIds.isArray() ||
                    !hasOnlyTextualSourceIds(sourceChunkIds)) {
                throw invalidResponse();
            }

            return objectMapper.treeToValue(response, LlmResponse.class);
        } catch (JsonProcessingException exception) {
            throw new LlmException(
                    Failure.INVALID_RESPONSE,
                    "The LLM provider returned an invalid response.",
                    exception
            );
        }
    }

    private static boolean hasOnlyTextualSourceIds(JsonNode sourceChunkIds) {
        for (JsonNode sourceChunkId : sourceChunkIds) {
            if (!sourceChunkId.isTextual() ||
                    sourceChunkId.asText().isBlank()) {
                return false;
            }
        }
        return true;
    }

    private static LlmException invalidResponse() {
        return new LlmException(
                Failure.INVALID_RESPONSE,
                "The LLM provider returned an invalid response."
        );
    }

    private static Client createClient(String apiKey) {
        HttpRetryOptions retryOptions = HttpRetryOptions.builder()
                .attempts(MAX_ATTEMPTS)
                .initialDelay(1.0)
                .maxDelay(4.0)
                .httpStatusCodes(408, 429, 500, 502, 503, 504)
                .build();

        HttpOptions httpOptions = HttpOptions.builder()
                .timeout(REQUEST_TIMEOUT_MILLIS)
                .retryOptions(retryOptions)
                .build();

        return Client.builder()
                .apiKey(apiKey)
                .httpOptions(httpOptions)
                .build();
    }

    private static boolean isTimeout(Throwable exception) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof SocketTimeoutException ||
                    cause instanceof InterruptedIOException ||
                    cause instanceof HttpTimeoutException) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }
}

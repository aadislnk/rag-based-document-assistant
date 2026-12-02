package com.askmydocs.service.llm;

import com.askmydocs.dto.llm.LlmResponse;
import com.askmydocs.exceptions.LlmException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GeminiLlmClientTest {

    @Test
    void reportsMissingApiKeyOnlyWhenGenerationIsRequested() {
        GeminiLlmClient client = new GeminiLlmClient(
                "",
                "gemini-3.5-flash-lite",
                new ObjectMapper()
        );

        LlmException exception = assertThrows(
                LlmException.class,
                () -> client.generate("system instruction", "user content")
        );

        assertEquals(
                LlmException.Failure.NOT_CONFIGURED,
                exception.getFailure()
        );
    }

    @Test
    void parsesAnswerableResponse() {
        LlmResponse response = client().parseResponse(
                """
                        {"answerable":true,"answer":"The document supports this answer.","sourceChunkIds":["8d3977ee-3f36-4eab-8b5a-b39012d72904"]}
                        """
        );

        assertEquals(
                new LlmResponse(
                        true,
                        "The document supports this answer.",
                        List.of(
                                "8d3977ee-3f36-4eab-8b5a-b39012d72904"
                        )
                ),
                response
        );
    }

    @Test
    void parsesUnanswerableResponse() {
        LlmResponse response = client().parseResponse(
                """
                        {"answerable":false,"answer":"The documents do not say.","sourceChunkIds":[]}
                        """
        );

        assertEquals(
                new LlmResponse(false, "The documents do not say.", List.of()),
                response
        );
    }

    @Test
    void rejectsMalformedMissingInvalidAndBlankResponseFields() {
        GeminiLlmClient client = client();

        assertThrows(
                LlmException.class,
                () -> client.parseResponse("{\"answerable\":true,")
        );
        assertThrows(
                LlmException.class,
                () -> client.parseResponse("{\"answer\":\"Answer only.\"}")
        );
        assertThrows(
                LlmException.class,
                () -> client.parseResponse(
                        "{\"answerable\":\"true\",\"answer\":\"Answer only.\"}"
                )
        );
        assertThrows(
                LlmException.class,
                () -> client.parseResponse("{\"answerable\":true,\"answer\":\" \"}")
        );
        assertThrows(
                LlmException.class,
                () -> client.parseResponse(
                        "{\"answerable\":true,\"answer\":\"ok\"} trailing"
                )
        );
        assertThrows(
                LlmException.class,
                () -> client.parseResponse(
                        "{\"answerable\":true,\"answer\":\"ok\",\"sourceChunkIds\":[],\"extra\":1}"
                )
        );
        assertThrows(
                LlmException.class,
                () -> client.parseResponse(
                        "{\"answerable\":true,\"answer\":\"ok\",\"sourceChunkIds\":\"not-an-array\"}"
                )
        );
        assertThrows(
                LlmException.class,
                () -> client.parseResponse(
                        "{\"answerable\":true,\"answer\":\"ok\",\"sourceChunkIds\":[null]}"
                )
        );
        assertDoesNotThrow(() -> client.parseResponse(
                "{\"answerable\":false,\"answer\":\"Insufficient evidence.\",\"sourceChunkIds\":[]}"
        ));
    }

    private static GeminiLlmClient client() {
        return new GeminiLlmClient(
                "",
                "gemini-3.5-flash-lite",
                new ObjectMapper()
        );
    }
}

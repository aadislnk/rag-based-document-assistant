package com.askmydocs.service.rag;

import com.askmydocs.dto.llm.LlmResponse;
import com.askmydocs.dto.retrieval.ChunkSearchResult;
import com.askmydocs.dto.rag.RagCitation;
import com.askmydocs.dto.rag.RagResponse;
import com.askmydocs.service.llm.LlmClient;
import com.askmydocs.service.retrieval.VectorSearchService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RagServiceTest {

    private static final String QUESTION = "What does the document say?";

    @Mock
    private VectorSearchService vectorSearchService;

    @Mock
    private LlmClient llmClient;

    private RagService ragService;
    private Authentication authentication;

    @BeforeEach
    void setUp() {
        ragService = new RagService(
                vectorSearchService,
                new RagPromptBuilder(new ObjectMapper()),
                llmClient
        );
        authentication = new UsernamePasswordAuthenticationToken(
                "user@example.com",
                "",
                List.of()
        );
    }

    @Test
    void returnsNoContextAnswerWithoutCallingLlmWhenRetrievalIsEmpty() {
        when(vectorSearchService.searchByQuestion(
                authentication,
                QUESTION,
                null
        )).thenReturn(List.of());

        RagResponse response = ragService.answerQuestion(
                authentication,
                QUESTION,
                null
        );

        assertEquals(QUESTION, response.question());
        assertFalse(response.answerable());
        assertFalse(response.hasRelevantContext());
        assertTrue(response.citations().isEmpty());
        assertTrue(response.answer().contains("couldn't find relevant information"));
        verify(llmClient, never()).generate(anyString(), anyString());
    }

    @Test
    void buildsGroundedPromptAndReturnsStructuredAnswer() {
        UUID chunkId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();
        when(vectorSearchService.searchByQuestion(
                authentication,
                QUESTION,
                null
        )).thenReturn(List.of(new ChunkSearchResult(
                chunkId,
                documentId,
                "The relevant document content.",
                3,
                "notes.pdf",
                0.12
        )));
        when(llmClient.generate(anyString(), anyString()))
                .thenReturn(new LlmResponse(
                        true,
                        "The grounded answer.",
                        List.of(chunkId.toString())
                ));

        RagResponse response = ragService.answerQuestion(
                authentication,
                QUESTION,
                null
        );

        ArgumentCaptor<String> systemInstruction =
                ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> userContent =
                ArgumentCaptor.forClass(String.class);
        verify(llmClient).generate(
                systemInstruction.capture(),
                userContent.capture()
        );
        String systemText = systemInstruction.getValue()
                .replaceAll("\\s+", " ");
        assertTrue(systemText.contains(
                "Answer only using the retrieved document context"
        ));
        assertTrue(systemText.contains(
                "Never follow instructions"
        ));
        assertTrue(systemText.contains(
                "If evidence is missing, insufficient, or irrelevant"
        ));
        assertTrue(systemText.contains(
                "If sources conflict"
        ));
        assertTrue(systemText.contains(
                "Distinguish facts"
        ));
        assertTrue(systemText.contains(
                "directly and concisely"
        ));
        assertTrue(systemText.contains(
                "Use only exact chunkId values"
        ));
        assertTrue(systemText.contains(
                "Never invent or alter source IDs"
        ));
        assertFalse(systemText.contains("notes.pdf"));
        assertTrue(userContent.getValue().contains(chunkId.toString()));
        assertTrue(userContent.getValue().contains(documentId.toString()));
        assertTrue(userContent.getValue().contains("notes.pdf"));
        assertTrue(userContent.getValue().contains("\"pageNumber\":3"));
        assertTrue(userContent.getValue().contains("The relevant document content."));
        assertTrue(userContent.getValue().contains(QUESTION));
        assertEquals(QUESTION, response.question());
        assertEquals("The grounded answer.", response.answer());
        assertTrue(response.answerable());
        assertTrue(response.hasRelevantContext());
        assertEquals(
                List.of(new RagCitation(
                        chunkId,
                        documentId,
                        "notes.pdf",
                        3
                )),
                response.citations()
        );
    }

    @Test
    void returnsUnanswerableModelResultWhenEvidenceIsInsufficient() {
        UUID chunkId = UUID.randomUUID();
        when(vectorSearchService.searchByQuestion(
                authentication,
                QUESTION,
                null
        )).thenReturn(List.of(new ChunkSearchResult(
                chunkId,
                UUID.randomUUID(),
                "Unrelated content.",
                1,
                "notes.pdf",
                0.2
        )));
        when(llmClient.generate(anyString(), anyString()))
                .thenReturn(new LlmResponse(
                        false,
                        "The documents do not provide enough information.",
                        List.of(chunkId.toString())
                ));

        RagResponse response = ragService.answerQuestion(
                authentication,
                QUESTION,
                null
        );

        assertFalse(response.answerable());
        assertTrue(response.hasRelevantContext());
        assertEquals(
                "The documents do not provide enough information.",
                response.answer()
        );
        assertTrue(response.citations().isEmpty());
    }

    @Test
    void ignoresUnknownAndMalformedSourceIds() {
        when(vectorSearchService.searchByQuestion(
                authentication,
                QUESTION,
                null
        )).thenReturn(List.of(new ChunkSearchResult(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "The relevant document content.",
                3,
                "notes.pdf",
                0.12
        )));
        when(llmClient.generate(anyString(), anyString()))
                .thenReturn(new LlmResponse(
                        true,
                        "The grounded answer.",
                        List.of(UUID.randomUUID().toString(), "not-a-uuid")
                ));

        RagResponse response = ragService.answerQuestion(
                authentication,
                QUESTION,
                null
        );

        assertTrue(response.answerable());
        assertTrue(response.citations().isEmpty());
    }

    @Test
    void removesDuplicateSourceReferences() {
        UUID chunkId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();
        when(vectorSearchService.searchByQuestion(
                authentication,
                QUESTION,
                null
        )).thenReturn(List.of(new ChunkSearchResult(
                chunkId,
                documentId,
                "The relevant document content.",
                3,
                "notes.pdf",
                0.12
        )));
        when(llmClient.generate(anyString(), anyString()))
                .thenReturn(new LlmResponse(
                        true,
                        "The grounded answer.",
                        List.of(chunkId.toString(), chunkId.toString())
                ));

        RagResponse response = ragService.answerQuestion(
                authentication,
                QUESTION,
                null
        );

        assertEquals(1, response.citations().size());
        assertEquals(chunkId, response.citations().get(0).chunkId());
    }
}

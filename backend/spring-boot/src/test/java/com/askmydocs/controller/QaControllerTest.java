package com.askmydocs.controller;

import com.askmydocs.dto.rag.RagCitation;
import com.askmydocs.dto.rag.RagResponse;
import com.askmydocs.security.CustomUserDetailsService;
import com.askmydocs.security.JwtAuthenticationFilter;
import com.askmydocs.security.JwtService;
import com.askmydocs.security.SecurityConfig;
import com.askmydocs.exceptions.ConversationNotFoundException;
import com.askmydocs.service.conversations.ConversationService;
import com.askmydocs.service.rag.RagService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.core.Authentication;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(QaController.class)
@ImportAutoConfiguration({
        ServletWebSecurityAutoConfiguration.class,
        SecurityFilterAutoConfiguration.class
})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@TestPropertySource(properties =
        "app.cors.allowed-origins=https://frontend.example.test,http://localhost:5173")
class QaControllerTest {

    private static final String EMAIL = "user@example.com";
    private static final String TOKEN = "test-token";
    private static final String QUESTION = "What does the document say?";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RagService ragService;

    @MockitoBean
    private ConversationService conversationService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService userDetailsService;

    @BeforeEach
    void setUp() {
        when(jwtService.extractEmail(TOKEN)).thenReturn(EMAIL);
        when(jwtService.isTokenValid(TOKEN, EMAIL)).thenReturn(true);
        when(userDetailsService.loadUserByUsername(EMAIL)).thenReturn(
                User.withUsername(EMAIL)
                        .password("unused")
                        .authorities("ROLE_USER")
                        .build()
        );
    }

    @Test
    void returnsAnswerWithCitationsAndPassesSelectedDocumentIds() throws Exception {
        UUID chunkId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();
        UUID selectedDocumentId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        when(conversationService.saveExchange(isNull(), any(), any()))
                .thenReturn(conversationId);
        when(ragService.answerQuestion(
                any(),
                eq(QUESTION),
                eq(List.of(selectedDocumentId))
        )).thenReturn(new RagResponse(
                QUESTION,
                true,
                "The grounded answer.",
                true,
                List.of(new RagCitation(
                        chunkId,
                        documentId,
                        "notes.pdf",
                        4
                ))
        ));

        mockMvc.perform(post("/api/qa/ask")
                        .header("Authorization", "Bearer " + TOKEN)
                        .contentType("application/json")
                        .content("""
                                {
                                  "question": "What does the document say?",
                                  "documentIds": ["%s"]
                                }
                                """.formatted(selectedDocumentId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversationId")
                        .value(conversationId.toString()))
                .andExpect(jsonPath("$.answerable").value(true))
                .andExpect(jsonPath("$.answer").value("The grounded answer."))
                .andExpect(jsonPath("$.citations[0].chunkId").value(chunkId.toString()))
                .andExpect(jsonPath("$.citations[0].documentId").value(documentId.toString()))
                .andExpect(jsonPath("$.citations[0].originalFilename").value("notes.pdf"))
                .andExpect(jsonPath("$.citations[0].pageNumber").value(4));

        ArgumentCaptor<Authentication> authenticationCaptor =
                ArgumentCaptor.forClass(Authentication.class);
        verify(ragService).answerQuestion(
                authenticationCaptor.capture(),
                eq(QUESTION),
                eq(List.of(selectedDocumentId))
        );
        assertEquals(
                EMAIL,
                authenticationCaptor.getValue().getName()
        );
        verify(conversationService).saveExchange(isNull(), any(), any());
    }

    @Test
    void returnsUnanswerableResponseAndPassesNullWhenDocumentIdsAreOmitted()
            throws Exception {
        UUID conversationId = UUID.randomUUID();
        when(conversationService.saveExchange(isNull(), any(), any()))
                .thenReturn(conversationId);
        when(ragService.answerQuestion(any(), eq(QUESTION), eq(null)))
                .thenReturn(new RagResponse(
                        QUESTION,
                        false,
                        "There is not enough evidence.",
                        true,
                        List.of()
                ));

        mockMvc.perform(post("/api/qa/ask")
                        .header("Authorization", "Bearer " + TOKEN)
                        .contentType("application/json")
                        .content("""
                                {"question":"What does the document say?"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversationId")
                        .value(conversationId.toString()))
                .andExpect(jsonPath("$.answerable").value(false))
                .andExpect(jsonPath("$.citations").isEmpty());

        verify(ragService).answerQuestion(any(), eq(QUESTION), eq(null));
    }

    @Test
    void validatesExistingConversationBeforeRagAndPersistsIntoIt()
            throws Exception {
        UUID conversationId = UUID.randomUUID();
        when(conversationService.saveExchange(eq(conversationId), any(), any()))
                .thenReturn(conversationId);
        when(ragService.answerQuestion(any(), eq(QUESTION), eq(null)))
                .thenReturn(new RagResponse(
                        QUESTION,
                        true,
                        "Answer.",
                        true,
                        List.of()
                ));

        mockMvc.perform(post("/api/qa/ask")
                        .header("Authorization", "Bearer " + TOKEN)
                        .contentType("application/json")
                        .content("""
                                {
                                  "question":"What does the document say?",
                                  "conversationId":"%s"
                                }
                                """.formatted(conversationId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversationId")
                        .value(conversationId.toString()));

        org.mockito.InOrder order = org.mockito.Mockito.inOrder(
                conversationService,
                ragService
        );
        order.verify(conversationService)
                .validateConversationAccess(eq(conversationId), any());
        order.verify(ragService)
                .answerQuestion(any(), eq(QUESTION), eq(null));
        verify(conversationService)
                .saveExchange(eq(conversationId), any(), any());
    }

    @Test
    void doesNotRunRagOrPersistWhenConversationIsNotOwned()
            throws Exception {
        UUID conversationId = UUID.randomUUID();
        org.mockito.Mockito.doThrow(new ConversationNotFoundException())
                .when(conversationService)
                .validateConversationAccess(eq(conversationId), any());

        mockMvc.perform(post("/api/qa/ask")
                        .header("Authorization", "Bearer " + TOKEN)
                        .contentType("application/json")
                        .content("""
                                {
                                  "question":"What does the document say?",
                                  "conversationId":"%s"
                                }
                                """.formatted(conversationId)))
                .andExpect(status().isNotFound());

        verify(ragService, never()).answerQuestion(any(), any(), any());
        verify(conversationService, never()).saveExchange(any(), any(), any());
    }

    @Test
    void doesNotPersistExchangeWhenRagGenerationFails() throws Exception {
        when(ragService.answerQuestion(any(), eq(QUESTION), eq(null)))
                .thenThrow(new RuntimeException("RAG failed"));

        mockMvc.perform(post("/api/qa/ask")
                        .header("Authorization", "Bearer " + TOKEN)
                        .contentType("application/json")
                        .content("""
                                {"question":"What does the document say?"}
                                """))
                .andExpect(status().isInternalServerError());

        verify(conversationService, never()).saveExchange(any(), any(), any());
    }

    @Test
    void rejectsBlankQuestion() throws Exception {
        mockMvc.perform(post("/api/qa/ask")
                        .header("Authorization", "Bearer " + TOKEN)
                        .contentType("application/json")
                        .content("""
                                {"question":"  "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.question").exists());

        verify(ragService, never()).answerQuestion(any(), any(), any());
    }

    @Test
    void rejectsQuestionLongerThanMaximum() throws Exception {
        String longQuestion = "q".repeat(2001);

        mockMvc.perform(post("/api/qa/ask")
                        .header("Authorization", "Bearer " + TOKEN)
                        .contentType("application/json")
                        .content("""
                                {"question":"%s"}
                                """.formatted(longQuestion)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.question").exists());

        verify(ragService, never()).answerQuestion(any(), any(), any());
    }

    @Test
    void rejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(post("/api/qa/ask")
                        .contentType("application/json")
                        .content("""
                                {"question":"What does the document say?"}
                                """))
                .andExpect(status().isUnauthorized());

        verify(ragService, never()).answerQuestion(any(), any(), any());
    }

    @Test
    void allowsConfiguredCrossOriginPreflight() throws Exception {
        mockMvc.perform(options("/api/qa/ask")
                        .header("Origin", "https://frontend.example.test")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        "Access-Control-Allow-Origin",
                        "https://frontend.example.test"
                ));
    }
}

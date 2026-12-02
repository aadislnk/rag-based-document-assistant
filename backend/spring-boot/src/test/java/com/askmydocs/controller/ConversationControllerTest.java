package com.askmydocs.controller;

import com.askmydocs.dto.conversations.ConversationMessageResponse;
import com.askmydocs.dto.conversations.ConversationResponse;
import com.askmydocs.dto.conversations.ConversationSummaryResponse;
import com.askmydocs.dto.rag.RagCitation;
import com.askmydocs.enums.ConversationMessageRole;
import com.askmydocs.exceptions.ConversationNotFoundException;
import com.askmydocs.security.CustomUserDetailsService;
import com.askmydocs.security.JwtAuthenticationFilter;
import com.askmydocs.security.JwtService;
import com.askmydocs.security.SecurityConfig;
import com.askmydocs.service.conversations.ConversationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ConversationController.class)
@ImportAutoConfiguration({
        ServletWebSecurityAutoConfiguration.class,
        SecurityFilterAutoConfiguration.class
})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class ConversationControllerTest {

    private static final String EMAIL = "owner@example.com";
    private static final String TOKEN = "test-token";
    private static final LocalDateTime CREATED_AT =
            LocalDateTime.of(2026, 1, 1, 10, 0);

    @Autowired
    private MockMvc mockMvc;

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
    void listsAuthenticatedUsersConversations() throws Exception {
        UUID conversationId = UUID.randomUUID();
        when(conversationService.getConversations(any()))
                .thenReturn(List.of(new ConversationSummaryResponse(
                        conversationId,
                        "Research",
                        CREATED_AT,
                        CREATED_AT
                )));

        mockMvc.perform(get("/api/conversations")
                        .header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(conversationId.toString()))
                .andExpect(jsonPath("$[0].title").value("Research"));

        Authentication authentication = captureListAuthentication();
        assertEquals(EMAIL, authentication.getName());
    }

    @Test
    void returnsConversationMessagesAndCitationSnapshots() throws Exception {
        UUID conversationId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID chunkId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();
        when(conversationService.getConversation(eq(conversationId), any()))
                .thenReturn(new ConversationResponse(
                        conversationId,
                        "Research",
                        CREATED_AT,
                        CREATED_AT,
                        List.of(new ConversationMessageResponse(
                                messageId,
                                ConversationMessageRole.ASSISTANT,
                                "Grounded answer.",
                                true,
                                CREATED_AT,
                                List.of(new RagCitation(
                                        chunkId,
                                        documentId,
                                        "report.pdf",
                                        7
                                ))
                        ))
                ));

        mockMvc.perform(get(
                        "/api/conversations/{id}",
                        conversationId
                ).header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messages[0].role").value("ASSISTANT"))
                .andExpect(jsonPath("$.messages[0].answerable").value(true))
                .andExpect(jsonPath("$.messages[0].citations[0].chunkId")
                        .value(chunkId.toString()))
                .andExpect(jsonPath("$.messages[0].citations[0].documentId")
                        .value(documentId.toString()))
                .andExpect(jsonPath("$.messages[0].citations[0].originalFilename")
                        .value("report.pdf"))
                .andExpect(jsonPath("$.messages[0].citations[0].pageNumber")
                        .value(7));

        verify(conversationService).getConversation(eq(conversationId), any());
    }

    @Test
    void createsConversationWithOptionalTitle() throws Exception {
        UUID conversationId = UUID.randomUUID();
        when(conversationService.createConversation(any(), eq("Research")))
                .thenReturn(new ConversationSummaryResponse(
                        conversationId,
                        "Research",
                        CREATED_AT,
                        CREATED_AT
                ));

        mockMvc.perform(post("/api/conversations")
                        .header("Authorization", "Bearer " + TOKEN)
                        .contentType("application/json")
                        .content("""
                                {"title":"Research"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(conversationId.toString()))
                .andExpect(jsonPath("$.title").value("Research"));

        ArgumentCaptor<Authentication> authenticationCaptor =
                ArgumentCaptor.forClass(Authentication.class);
        verify(conversationService).createConversation(
                authenticationCaptor.capture(),
                eq("Research")
        );
        Authentication authentication = authenticationCaptor.getValue();
        assertEquals(EMAIL, authentication.getName());
    }

    @Test
    void createsConversationWithoutRequestBodyUsingDefaultTitle()
            throws Exception {
        when(conversationService.createConversation(any(), isNull()))
                .thenReturn(new ConversationSummaryResponse(
                        UUID.randomUUID(),
                        "New conversation",
                        CREATED_AT,
                        CREATED_AT
                ));

        mockMvc.perform(post("/api/conversations")
                        .header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("New conversation"));

        verify(conversationService).createConversation(any(), isNull());
    }

    @Test
    void rejectsBlankConversationTitle() throws Exception {
        mockMvc.perform(post("/api/conversations")
                        .header("Authorization", "Bearer " + TOKEN)
                        .contentType("application/json")
                        .content("""
                                {"title":"  "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.title").exists());

        verify(conversationService, never()).createConversation(any(), any());
    }

    @Test
    void deletesAuthenticatedUsersConversation() throws Exception {
        UUID conversationId = UUID.randomUUID();

        mockMvc.perform(delete(
                        "/api/conversations/{id}",
                        conversationId
                ).header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isNoContent());

        ArgumentCaptor<Authentication> authenticationCaptor =
                ArgumentCaptor.forClass(Authentication.class);
        verify(conversationService).deleteConversation(
                eq(conversationId),
                authenticationCaptor.capture()
        );
        Authentication authentication = authenticationCaptor.getValue();
        assertEquals(EMAIL, authentication.getName());
    }

    @Test
    void returnsNotFoundForUnavailableConversation() throws Exception {
        UUID conversationId = UUID.randomUUID();
        when(conversationService.getConversation(eq(conversationId), any()))
                .thenThrow(new ConversationNotFoundException());

        mockMvc.perform(get(
                        "/api/conversations/{id}",
                        conversationId
                ).header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Conversation not found."));
    }

    @Test
    void requiresAuthenticationForConversationOperations() throws Exception {
        UUID conversationId = UUID.randomUUID();

        mockMvc.perform(get("/api/conversations"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/conversations/{id}", conversationId))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/conversations"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/conversations/{id}", conversationId))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(conversationService);
    }

    private Authentication captureListAuthentication() {
        ArgumentCaptor<Authentication> authenticationCaptor =
                ArgumentCaptor.forClass(Authentication.class);
        verify(conversationService).getConversations(
                authenticationCaptor.capture()
        );
        return authenticationCaptor.getValue();
    }
}

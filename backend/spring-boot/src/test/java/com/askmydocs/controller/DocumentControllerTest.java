package com.askmydocs.controller;

import com.askmydocs.security.CustomUserDetailsService;
import com.askmydocs.security.JwtAuthenticationFilter;
import com.askmydocs.security.JwtService;
import com.askmydocs.security.SecurityConfig;
import com.askmydocs.service.documents.DocumentContent;
import com.askmydocs.service.documents.DocumentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DocumentController.class)
@ImportAutoConfiguration({
        ServletWebSecurityAutoConfiguration.class,
        SecurityFilterAutoConfiguration.class
})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class DocumentControllerTest {

    private static final String EMAIL = "owner@example.com";
    private static final String TOKEN = "test-token";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DocumentService documentService;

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
    void servesPdfInlineForAuthenticatedRequest() throws Exception {
        UUID documentId = UUID.randomUUID();
        byte[] pdf = "%PDF-test".getBytes();
        when(documentService.getDocumentContent(
                eq(documentId),
                any()
        )).thenReturn(new DocumentContent("report.pdf", pdf));

        mockMvc.perform(get("/api/documents/{id}/content", documentId)
                        .header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(content().bytes(pdf))
                .andExpect(header().string(
                        "Content-Disposition",
                        org.hamcrest.Matchers.startsWith("inline;")
                ))
                .andExpect(header().string(
                        "X-Content-Type-Options",
                        "nosniff"
                ));

        verify(documentService).getDocumentContent(
                eq(documentId),
                any()
        );
    }

    @Test
    void rejectsUnauthenticatedPdfRequest() throws Exception {
        mockMvc.perform(get(
                "/api/documents/{id}/content",
                UUID.randomUUID()
        ))
                .andExpect(status().isUnauthorized());

        verify(documentService, never()).getDocumentContent(any(), any());
    }
}

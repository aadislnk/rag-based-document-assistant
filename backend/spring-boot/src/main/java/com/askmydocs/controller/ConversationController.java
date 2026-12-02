package com.askmydocs.controller;

import com.askmydocs.dto.conversations.ConversationResponse;
import com.askmydocs.dto.conversations.ConversationSummaryResponse;
import com.askmydocs.dto.conversations.CreateConversationRequest;
import com.askmydocs.service.conversations.ConversationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/conversations")
@RequiredArgsConstructor
public class ConversationController {

    private final ConversationService conversationService;

    @GetMapping
    public ResponseEntity<List<ConversationSummaryResponse>> getConversations(
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                conversationService.getConversations(authentication)
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<ConversationResponse> getConversation(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                conversationService.getConversation(id, authentication)
        );
    }

    @PostMapping
    public ResponseEntity<ConversationSummaryResponse> createConversation(
            @Valid @RequestBody(required = false)
            CreateConversationRequest request,
            Authentication authentication
    ) {
        String title = request == null ? null : request.title();
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(conversationService.createConversation(
                        authentication,
                        title
                ));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteConversation(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        conversationService.deleteConversation(id, authentication);
        return ResponseEntity.noContent().build();
    }
}

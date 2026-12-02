package com.askmydocs.controller;

import com.askmydocs.dto.rag.AskQuestionRequest;
import com.askmydocs.dto.rag.RagResponse;
import com.askmydocs.service.conversations.ConversationService;
import com.askmydocs.service.rag.RagService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/qa")
@RequiredArgsConstructor
public class QaController {

    private final RagService ragService;
    private final ConversationService conversationService;

    @PostMapping("/ask")
    public ResponseEntity<RagResponse> ask(
            @Valid @RequestBody AskQuestionRequest request,
            Authentication authentication
    ) {
        if (request.conversationId() != null) {
            conversationService.validateConversationAccess(
                    request.conversationId(),
                    authentication
            );
        }

        RagResponse response = ragService.answerQuestion(
                authentication,
                request.question(),
                request.documentIds()
        );
        UUID conversationId = conversationService.saveExchange(
                request.conversationId(),
                authentication,
                response
        );
        return ResponseEntity.ok(response.withConversationId(conversationId));
    }
}

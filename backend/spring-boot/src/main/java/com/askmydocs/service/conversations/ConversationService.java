package com.askmydocs.service.conversations;

import com.askmydocs.dto.conversations.ConversationMessageResponse;
import com.askmydocs.dto.conversations.ConversationResponse;
import com.askmydocs.dto.conversations.ConversationSummaryResponse;
import com.askmydocs.dto.rag.RagCitation;
import com.askmydocs.dto.rag.RagResponse;
import com.askmydocs.entity.Conversation;
import com.askmydocs.entity.ConversationCitation;
import com.askmydocs.entity.ConversationMessage;
import com.askmydocs.entity.User;
import com.askmydocs.enums.ConversationMessageRole;
import com.askmydocs.exceptions.ConversationNotFoundException;
import com.askmydocs.repository.ConversationCitationRepository;
import com.askmydocs.repository.ConversationMessageRepository;
import com.askmydocs.repository.ConversationRepository;
import com.askmydocs.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ConversationService {

    private static final String DEFAULT_TITLE = "New conversation";
    private static final int MAX_TITLE_LENGTH = 80;

    private final ConversationRepository conversationRepository;
    private final ConversationMessageRepository messageRepository;
    private final ConversationCitationRepository citationRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<ConversationSummaryResponse> getConversations(
            Authentication authentication
    ) {
        User owner = getAuthenticatedUser(authentication);
        return conversationRepository
                .findAllByOwner_IdOrderByUpdatedAtDescCreatedAtDesc(owner.getId())
                .stream()
                .map(ConversationSummaryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ConversationResponse getConversation(
            UUID conversationId,
            Authentication authentication
    ) {
        User owner = getAuthenticatedUser(authentication);
        Conversation conversation = findOwnedConversation(
                conversationId,
                owner.getId()
        );

        List<ConversationMessage> messages =
                messageRepository
                        .findAllByConversation_IdOrderByCreatedAtAscIdAsc(
                                conversationId
                        );
        Map<UUID, List<RagCitation>> citationsByMessageId =
                getCitationsByMessageId(messages);

        List<ConversationMessageResponse> messageResponses = messages.stream()
                .map(message -> new ConversationMessageResponse(
                        message.getId(),
                        message.getRole(),
                        message.getContent(),
                        message.getAnswerable(),
                        message.getCreatedAt(),
                        citationsByMessageId.getOrDefault(
                                message.getId(),
                                List.of()
                        )
                ))
                .toList();

        return new ConversationResponse(
                conversation.getId(),
                conversation.getTitle(),
                conversation.getCreatedAt(),
                conversation.getUpdatedAt(),
                messageResponses
        );
    }

    @Transactional
    public ConversationSummaryResponse createConversation(
            Authentication authentication,
            String title
    ) {
        User owner = getAuthenticatedUser(authentication);
        Conversation conversation = new Conversation();
        conversation.setOwner(owner);
        conversation.setTitle(
                title == null ? DEFAULT_TITLE : title.trim()
        );

        return ConversationSummaryResponse.from(
                conversationRepository.save(conversation)
        );
    }

    @Transactional
    public UUID saveExchange(
            UUID conversationId,
            Authentication authentication,
            RagResponse response
    ) {
        User owner = getAuthenticatedUser(authentication);
        Conversation conversation;
        if (conversationId == null) {
            conversation = new Conversation();
            conversation.setOwner(owner);
            conversation.setTitle(DEFAULT_TITLE);
            conversation = conversationRepository.save(conversation);
        } else {
            conversation = findOwnedConversation(
                    conversationId,
                    owner.getId()
            );
        }

        boolean firstMessage =
                !messageRepository.existsByConversation_Id(conversation.getId());

        ConversationMessage userMessage = new ConversationMessage();
        userMessage.setConversation(conversation);
        userMessage.setRole(ConversationMessageRole.USER);
        userMessage.setContent(response.question());
        messageRepository.save(userMessage);

        ConversationMessage assistantMessage = new ConversationMessage();
        assistantMessage.setConversation(conversation);
        assistantMessage.setRole(ConversationMessageRole.ASSISTANT);
        assistantMessage.setContent(response.answer());
        assistantMessage.setAnswerable(response.answerable());
        ConversationMessage savedAssistantMessage =
                messageRepository.save(assistantMessage);

        List<ConversationCitation> citations = new ArrayList<>();
        for (int i = 0; i < response.citations().size(); i++) {
            RagCitation sourceCitation = response.citations().get(i);
            ConversationCitation citation = new ConversationCitation();
            citation.setMessage(savedAssistantMessage);
            citation.setChunkId(sourceCitation.chunkId());
            citation.setDocumentId(sourceCitation.documentId());
            citation.setOriginalFilename(sourceCitation.originalFilename());
            citation.setPageNumber(sourceCitation.pageNumber());
            citation.setCitationOrder(i);
            citations.add(citation);
        }
        citationRepository.saveAll(citations);

        if (firstMessage) {
            conversation.setTitle(titleFromQuestion(response.question()));
        }
        conversation.setUpdatedAt(LocalDateTime.now());
        conversationRepository.save(conversation);
        return conversation.getId();
    }

    @Transactional(readOnly = true)
    public void validateConversationAccess(
            UUID conversationId,
            Authentication authentication
    ) {
        User owner = getAuthenticatedUser(authentication);
        findOwnedConversation(conversationId, owner.getId());
    }

    private String titleFromQuestion(String question) {
        String title = question.trim();
        if (title.codePointCount(0, title.length()) > MAX_TITLE_LENGTH) {
            int end = title.offsetByCodePoints(0, MAX_TITLE_LENGTH - 3);
            return title.substring(0, end) + "...";
        }
        return title;
    }

    @Transactional
    public void deleteConversation(
            UUID conversationId,
            Authentication authentication
    ) {
        User owner = getAuthenticatedUser(authentication);
        Conversation conversation = findOwnedConversation(
                conversationId,
                owner.getId()
        );
        conversationRepository.delete(conversation);
    }

    private Map<UUID, List<RagCitation>> getCitationsByMessageId(
            List<ConversationMessage> messages
    ) {
        if (messages.isEmpty()) {
            return Map.of();
        }

        List<UUID> messageIds = messages.stream()
                .map(ConversationMessage::getId)
                .toList();
        Map<UUID, List<RagCitation>> citationsByMessageId = new HashMap<>();

        for (ConversationCitation citation :
                citationRepository
                        .findAllByMessage_IdInOrderByCitationOrderAsc(
                                messageIds
                        )) {
            citationsByMessageId
                    .computeIfAbsent(
                            citation.getMessage().getId(),
                            ignored -> new ArrayList<>()
                    )
                    .add(new RagCitation(
                            citation.getChunkId(),
                            citation.getDocumentId(),
                            citation.getOriginalFilename(),
                            citation.getPageNumber()
                    ));
        }

        return citationsByMessageId;
    }

    private Conversation findOwnedConversation(
            UUID conversationId,
            UUID ownerId
    ) {
        return conversationRepository
                .findByIdAndOwner_Id(conversationId, ownerId)
                .orElseThrow(ConversationNotFoundException::new);
    }

    private User getAuthenticatedUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new InsufficientAuthenticationException(
                    "Authentication required."
            );
        }

        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new InsufficientAuthenticationException(
                        "Authenticated user not found."
                ));
    }
}

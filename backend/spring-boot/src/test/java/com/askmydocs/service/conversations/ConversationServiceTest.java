package com.askmydocs.service.conversations;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatcher;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConversationServiceTest {

    private static final String EMAIL = "owner@example.com";
    private static final LocalDateTime CREATED_AT =
            LocalDateTime.of(2026, 1, 1, 10, 0);

    @Mock
    private ConversationRepository conversationRepository;

    @Mock
    private ConversationMessageRepository messageRepository;

    @Mock
    private ConversationCitationRepository citationRepository;

    @Mock
    private UserRepository userRepository;

    private User owner;

    private ConversationService conversationService;
    private Authentication authentication;
    private UUID ownerId;

    @BeforeEach
    void setUp() {
        conversationService = new ConversationService(
                conversationRepository,
                messageRepository,
                citationRepository,
                userRepository
        );
        authentication = new UsernamePasswordAuthenticationToken(
                EMAIL,
                "",
                List.of()
        );
        ownerId = UUID.randomUUID();
        owner = new User();
        owner.setId(ownerId);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(owner));
    }

    @Test
    void listsOnlyAuthenticatedOwnersConversationsInRepositoryOrder() {
        Conversation conversation = conversation(
                UUID.randomUUID(),
                "Research",
                CREATED_AT,
                CREATED_AT.plusMinutes(2)
        );
        when(conversationRepository
                .findAllByOwner_IdOrderByUpdatedAtDescCreatedAtDesc(ownerId))
                .thenReturn(List.of(conversation));

        List<ConversationSummaryResponse> result =
                conversationService.getConversations(authentication);

        assertEquals(1, result.size());
        assertEquals(conversation.getId(), result.get(0).id());
        assertEquals("Research", result.get(0).title());
        verify(conversationRepository)
                .findAllByOwner_IdOrderByUpdatedAtDescCreatedAtDesc(ownerId);
    }

    @Test
    void returnsChronologicalMessagesAndCitationMetadataSnapshots() {
        UUID conversationId = UUID.randomUUID();
        UUID userMessageId = UUID.randomUUID();
        UUID assistantMessageId = UUID.randomUUID();
        UUID chunkId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();
        Conversation conversation = conversation(
                conversationId,
                "Research",
                CREATED_AT,
                CREATED_AT.plusMinutes(2)
        );
        ConversationMessage userMessage = message(
                userMessageId,
                conversation,
                ConversationMessageRole.USER,
                "What is the finding?",
                null,
                CREATED_AT
        );
        ConversationMessage assistantMessage = message(
                assistantMessageId,
                conversation,
                ConversationMessageRole.ASSISTANT,
                "The finding is supported.",
                true,
                CREATED_AT.plusSeconds(1)
        );
        ConversationCitation citation = new ConversationCitation();
        citation.setMessage(assistantMessage);
        citation.setChunkId(chunkId);
        citation.setDocumentId(documentId);
        citation.setOriginalFilename("report.pdf");
        citation.setPageNumber(3);
        citation.setCitationOrder(0);

        when(conversationRepository.findByIdAndOwner_Id(
                conversationId,
                ownerId
        )).thenReturn(Optional.of(conversation));
        when(messageRepository
                .findAllByConversation_IdOrderByCreatedAtAscIdAsc(
                        conversationId
                ))
                .thenReturn(List.of(userMessage, assistantMessage));
        when(citationRepository
                .findAllByMessage_IdInOrderByCitationOrderAsc(
                        List.of(userMessageId, assistantMessageId)
                ))
                .thenReturn(List.of(citation));

        ConversationResponse response =
                conversationService.getConversation(
                        conversationId,
                        authentication
                );

        assertEquals(conversationId, response.id());
        assertEquals(2, response.messages().size());
        assertEquals(
                ConversationMessageRole.USER,
                response.messages().get(0).role()
        );
        assertEquals(
                ConversationMessageRole.ASSISTANT,
                response.messages().get(1).role()
        );
        assertEquals(Boolean.TRUE, response.messages().get(1).answerable());
        assertEquals(
                List.of(new RagCitation(
                        chunkId,
                        documentId,
                        "report.pdf",
                        3
                )),
                response.messages().get(1).citations()
        );
        verify(conversationRepository)
                .findByIdAndOwner_Id(conversationId, ownerId);
    }

    @Test
    void doesNotReadMessagesWhenConversationIsNotOwned() {
        UUID conversationId = UUID.randomUUID();
        when(conversationRepository.findByIdAndOwner_Id(
                conversationId,
                ownerId
        )).thenReturn(Optional.empty());

        assertThrows(
                ConversationNotFoundException.class,
                () -> conversationService.getConversation(
                        conversationId,
                        authentication
                )
        );

        verify(messageRepository, never())
                .findAllByConversation_IdOrderByCreatedAtAscIdAsc(any());
    }

    @Test
    void createsConversationForAuthenticatedOwnerWithDefaultTitle() {
        UUID conversationId = UUID.randomUUID();
        when(conversationRepository.save(any(Conversation.class)))
                .thenAnswer(invocation -> {
                    Conversation saved = invocation.getArgument(0);
                    saved.setId(conversationId);
                    saved.setCreatedAt(CREATED_AT);
                    saved.setUpdatedAt(CREATED_AT);
                    return saved;
                });

        ConversationSummaryResponse response =
                conversationService.createConversation(
                        authentication,
                        null
                );

        assertEquals(conversationId, response.id());
        assertEquals("New conversation", response.title());
        verify(conversationRepository).save(any(Conversation.class));
    }

    @Test
    void deletesOnlyConversationResolvedForAuthenticatedOwner() {
        UUID conversationId = UUID.randomUUID();
        Conversation conversation = conversation(
                conversationId,
                "Research",
                CREATED_AT,
                CREATED_AT
        );
        when(conversationRepository.findByIdAndOwner_Id(
                conversationId,
                ownerId
        )).thenReturn(Optional.of(conversation));

        conversationService.deleteConversation(
                conversationId,
                authentication
        );

        verify(conversationRepository)
                .findByIdAndOwner_Id(conversationId, ownerId);
        verify(conversationRepository).delete(conversation);
    }

    @Test
    void persistsExchangeAndCitationMetadataForOwnedConversation() {
        UUID conversationId = UUID.randomUUID();
        UUID chunkId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();
        Conversation conversation = conversation(
                conversationId,
                "Research",
                CREATED_AT,
                CREATED_AT
        );
        when(conversationRepository.findByIdAndOwner_Id(
                conversationId,
                ownerId
        )).thenReturn(Optional.of(conversation));
        when(messageRepository.save(any(ConversationMessage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        conversationService.saveExchange(
                conversationId,
                authentication,
                new RagResponse(
                        "What is the finding?",
                        true,
                        "The finding is supported.",
                        true,
                        List.of(new RagCitation(
                                chunkId,
                                documentId,
                                "report.pdf",
                                3
                        ))
                )
        );

        ArgumentCaptor<ConversationMessage> messageCaptor =
                ArgumentCaptor.forClass(ConversationMessage.class);
        verify(messageRepository, times(2)).save(messageCaptor.capture());
        List<ConversationMessage> savedMessages = messageCaptor.getAllValues();
        assertEquals(ConversationMessageRole.USER, savedMessages.get(0).getRole());
        assertEquals("What is the finding?", savedMessages.get(0).getContent());
        assertNull(savedMessages.get(0).getAnswerable());
        assertEquals(
                ConversationMessageRole.ASSISTANT,
                savedMessages.get(1).getRole()
        );
        assertEquals(Boolean.TRUE, savedMessages.get(1).getAnswerable());

        ArgumentMatcher<Iterable<ConversationCitation>> citationMatcher =
                citations -> {
                    var savedCitation = citations.iterator().next();
                    assertEquals(
                            savedMessages.get(1),
                            savedCitation.getMessage()
                    );
                    assertEquals(chunkId, savedCitation.getChunkId());
                    assertEquals(documentId, savedCitation.getDocumentId());
                    assertEquals(
                            "report.pdf",
                            savedCitation.getOriginalFilename()
                    );
                    assertEquals(3, savedCitation.getPageNumber());
                    assertEquals(0, savedCitation.getCitationOrder());
                    return true;
                };
        verify(citationRepository).saveAll(argThat(citationMatcher));
        verify(conversationRepository).save(conversation);
        assertTrue(conversation.getUpdatedAt().isAfter(CREATED_AT));
        assertEquals("What is the finding?", conversation.getTitle());
        verify(messageRepository).existsByConversation_Id(conversationId);
    }

    @Test
    void createsConversationAndUsesFirstQuestionAsBoundedTitle() {
        UUID conversationId = UUID.randomUUID();
        when(conversationRepository.save(any(Conversation.class)))
                .thenAnswer(invocation -> {
                    Conversation saved = invocation.getArgument(0);
                    saved.setId(conversationId);
                    saved.setCreatedAt(CREATED_AT);
                    saved.setUpdatedAt(CREATED_AT);
                    return saved;
                });
        when(messageRepository.save(any(ConversationMessage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        String question = "q".repeat(100);

        UUID savedConversationId = conversationService.saveExchange(
                null,
                authentication,
                new RagResponse(question, false, "No answer.", false, List.of())
        );

        assertEquals(conversationId, savedConversationId);
        ArgumentCaptor<Conversation> conversationCaptor =
                ArgumentCaptor.forClass(Conversation.class);
        verify(conversationRepository, times(2))
                .save(conversationCaptor.capture());
        Conversation savedConversation = conversationCaptor.getAllValues().get(0);
        assertEquals(owner, savedConversation.getOwner());
        assertEquals(80, savedConversation.getTitle().length());
        assertTrue(savedConversation.getTitle().endsWith("..."));
        ArgumentCaptor<ConversationMessage> messageCaptor =
                ArgumentCaptor.forClass(ConversationMessage.class);
        verify(messageRepository, times(2)).save(messageCaptor.capture());
        assertTrue(messageCaptor.getAllValues().stream()
                .allMatch(message -> message.getConversation() == savedConversation));
    }

    @Test
    void doesNotChangeTitleForSubsequentQuestion() {
        UUID conversationId = UUID.randomUUID();
        Conversation conversation = conversation(
                conversationId,
                "First question",
                CREATED_AT,
                CREATED_AT
        );
        when(conversationRepository.findByIdAndOwner_Id(
                conversationId,
                ownerId
        )).thenReturn(Optional.of(conversation));
        when(messageRepository.existsByConversation_Id(conversationId))
                .thenReturn(true);
        when(messageRepository.save(any(ConversationMessage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        conversationService.saveExchange(
                conversationId,
                authentication,
                new RagResponse(
                        "A later question",
                        false,
                        "No answer.",
                        false,
                        List.of()
                )
        );

        assertEquals("First question", conversation.getTitle());
    }

    @Test
    void doesNotPersistExchangeWhenConversationIsNotOwned() {
        UUID conversationId = UUID.randomUUID();
        when(conversationRepository.findByIdAndOwner_Id(
                conversationId,
                ownerId
        )).thenReturn(Optional.empty());

        assertThrows(
                ConversationNotFoundException.class,
                () -> conversationService.saveExchange(
                        conversationId,
                        authentication,
                        new RagResponse(
                                "Question",
                                false,
                                "No answer.",
                                false,
                                List.of()
                        )
                )
        );

        verify(messageRepository, never()).save(any(ConversationMessage.class));
        verify(citationRepository, never()).saveAll(any());
    }

    private Conversation conversation(
            UUID id,
            String title,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        Conversation conversation = new Conversation();
        conversation.setId(id);
        conversation.setOwner(owner);
        conversation.setTitle(title);
        conversation.setCreatedAt(createdAt);
        conversation.setUpdatedAt(updatedAt);
        return conversation;
    }

    private ConversationMessage message(
            UUID id,
            Conversation conversation,
            ConversationMessageRole role,
            String content,
            Boolean answerable,
            LocalDateTime createdAt
    ) {
        ConversationMessage message = new ConversationMessage();
        message.setId(id);
        message.setConversation(conversation);
        message.setRole(role);
        message.setContent(content);
        message.setAnswerable(answerable);
        message.setCreatedAt(createdAt);
        return message;
    }
}

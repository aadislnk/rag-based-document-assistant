package com.askmydocs.repository;

import com.askmydocs.entity.ConversationMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ConversationMessageRepository
        extends JpaRepository<ConversationMessage, UUID> {

    List<ConversationMessage> findAllByConversation_IdOrderByCreatedAtAscIdAsc(
            UUID conversationId
    );

    boolean existsByConversation_Id(UUID conversationId);
}

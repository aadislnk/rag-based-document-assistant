package com.askmydocs.repository;

import com.askmydocs.entity.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConversationRepository
        extends JpaRepository<Conversation, UUID> {

    List<Conversation> findAllByOwner_IdOrderByUpdatedAtDescCreatedAtDesc(
            UUID ownerId
    );

    Optional<Conversation> findByIdAndOwner_Id(
            UUID conversationId,
            UUID ownerId
    );
}

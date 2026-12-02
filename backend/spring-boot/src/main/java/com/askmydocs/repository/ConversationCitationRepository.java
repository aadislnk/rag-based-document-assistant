package com.askmydocs.repository;

import com.askmydocs.entity.ConversationCitation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ConversationCitationRepository
        extends JpaRepository<ConversationCitation, UUID> {

    List<ConversationCitation> findAllByMessage_IdInOrderByCitationOrderAsc(
            Collection<UUID> messageIds
    );
}

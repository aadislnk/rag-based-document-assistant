package com.askmydocs.repository;

import com.askmydocs.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DocumentRepository extends JpaRepository<Document, UUID> {

    List<Document> findAllByOwner_IdOrderByCreatedAtDesc(UUID ownerId);

    Optional<Document> findByIdAndOwner_Id(UUID documentId, UUID ownerId);

    boolean existsByIdAndOwner_Id(UUID documentId, UUID ownerId);

    void deleteByIdAndOwner_Id(UUID documentId, UUID ownerId);
}

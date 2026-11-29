
package com.askmydocs.repository;

import com.askmydocs.entity.DocumentChunk;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DocumentChunkRepository
        extends JpaRepository<DocumentChunk, UUID> {

    List<DocumentChunk> findAllByDocument_IdOrderByChunkIndexAsc(
            UUID documentId
    );

    long countByDocument_Id(UUID documentId);

    void deleteAllByDocument_Id(UUID documentId);
}

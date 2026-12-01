package com.askmydocs.service.retrieval;

import com.askmydocs.dto.retrieval.ChunkSearchResult;
import com.askmydocs.entity.User;
import com.askmydocs.enums.DocumentStatus;
import com.askmydocs.repository.DocumentRepository;
import com.askmydocs.repository.UserRepository;
import com.askmydocs.repository.VectorSearchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VectorSearchService {

    private static final int EMBEDDING_DIMENSIONS = 384;

    private final UserRepository userRepository;
    private final DocumentRepository documentRepository;
    private final VectorSearchRepository vectorSearchRepository;

    @Value("${app.retrieval.top-k:5}")
    private int topK;

    @Value("${app.retrieval.max-cosine-distance:0.30}")
    private double maxCosineDistance;

    @Transactional(readOnly = true)
    public List<ChunkSearchResult> search(
            Authentication authentication,
            List<Float> questionEmbedding,
            List<UUID> selectedDocumentIds
    ) {
        UUID ownerId = getAuthenticatedUserId(authentication);
        validateEmbedding(questionEmbedding);
        validateConfiguration();

        if (selectedDocumentIds != null) {
            selectedDocumentIds = validateSelectedDocuments(
                    selectedDocumentIds,
                    ownerId
            );
            if (selectedDocumentIds.isEmpty()) {
                return List.of();
            }
        }

        return vectorSearchRepository.search(
                ownerId,
                questionEmbedding,
                selectedDocumentIds,
                maxCosineDistance,
                topK
        );
    }

    private UUID getAuthenticatedUserId(Authentication authentication) {
        if (authentication == null ||
                !authentication.isAuthenticated() ||
                authentication.getName() == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required."
            );
        }

        return userRepository.findByEmail(authentication.getName())
                .map(User::getId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authenticated user not found."
                ));
    }

    private static void validateEmbedding(List<Float> embedding) {
        if (embedding == null || embedding.size() != EMBEDDING_DIMENSIONS) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Question embedding must contain exactly 384 values."
            );
        }

        if (embedding.stream().anyMatch(value ->
                value == null || !Float.isFinite(value))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Question embedding values must be finite numbers."
            );
        }
    }

    private void validateConfiguration() {
        if (topK < 1 ||
                !Double.isFinite(maxCosineDistance) ||
                maxCosineDistance < 0 ||
                maxCosineDistance > 2) {
            throw new IllegalStateException(
                    "Vector retrieval configuration is invalid."
            );
        }
    }

    private List<UUID> validateSelectedDocuments(
            List<UUID> selectedDocumentIds,
            UUID ownerId
    ) {
        Set<UUID> uniqueDocumentIds = new HashSet<>();
        for (UUID documentId : selectedDocumentIds) {
            if (documentId == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Selected document IDs cannot contain null values."
                );
            }
            uniqueDocumentIds.add(documentId);
        }

        if (uniqueDocumentIds.isEmpty()) {
            return List.of();
        }

        if (documentRepository.countByIdInAndOwner_IdAndStatus(
                uniqueDocumentIds,
                ownerId,
                DocumentStatus.READY
        ) != uniqueDocumentIds.size()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "One or more selected documents were not found."
            );
        }

        return List.copyOf(uniqueDocumentIds);
    }
}

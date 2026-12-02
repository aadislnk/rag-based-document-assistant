package com.askmydocs.service.retrieval;

import com.askmydocs.dto.aiservice.EmbedTextsResponse;
import com.askmydocs.dto.retrieval.ChunkSearchResult;
import com.askmydocs.entity.User;
import com.askmydocs.enums.DocumentStatus;
import com.askmydocs.repository.DocumentRepository;
import com.askmydocs.repository.UserRepository;
import com.askmydocs.repository.VectorSearchRepository;
import com.askmydocs.service.aiservice.AiServiceClient;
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
    private final AiServiceClient aiServiceClient;

    @Value("${app.retrieval.top-k:5}")
    private int topK;

    @Value("${app.retrieval.max-cosine-distance:0.30}")
    private double maxCosineDistance;

    public List<ChunkSearchResult> searchByQuestion(
            Authentication authentication,
            String question,
            List<UUID> selectedDocumentIds
    ) {
        getAuthenticatedUserId(authentication);

        if (question == null || question.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Question cannot be empty."
            );
        }

        EmbedTextsResponse response = aiServiceClient.embedTexts(
                List.of(question)
        );
        List<Float> questionEmbedding = validateQuestionEmbedding(response);

        return search(
                authentication,
                questionEmbedding,
                selectedDocumentIds
        );
    }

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

    private static List<Float> validateQuestionEmbedding(
            EmbedTextsResponse response
    ) {
        if (response == null ||
                response.getCount() == null ||
                response.getCount() != 1 ||
                response.getDimensions() == null ||
                response.getDimensions() != EMBEDDING_DIMENSIONS ||
                response.getEmbeddings() == null ||
                response.getEmbeddings().size() != 1) {
            throw new IllegalStateException(
                    "Python returned an invalid question embedding response."
            );
        }

        List<Float> embedding = response.getEmbeddings().get(0);
        if (embedding == null ||
                embedding.size() != EMBEDDING_DIMENSIONS ||
                embedding.stream().anyMatch(value ->
                        value == null || !Float.isFinite(value))) {
            throw new IllegalStateException(
                    "Python returned an invalid question embedding."
            );
        }

        return embedding;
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

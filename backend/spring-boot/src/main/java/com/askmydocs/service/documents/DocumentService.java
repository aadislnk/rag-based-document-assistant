
package com.askmydocs.service.documents;

import com.askmydocs.dto.aiservice.ProcessPdfResponse;
import com.askmydocs.dto.documents.DocumentResponse;
import com.askmydocs.entity.Document;
import com.askmydocs.entity.User;
import com.askmydocs.enums.DocumentStatus;
import com.askmydocs.repository.DocumentRepository;
import com.askmydocs.repository.UserRepository;
import com.askmydocs.service.aiservice.AiServiceClient;

import lombok.RequiredArgsConstructor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private static final Logger log =
            LoggerFactory.getLogger(DocumentService.class);

    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final AiServiceClient aiServiceClient;
    private final DocumentIngestionPersistenceService ingestionPersistenceService;

    public DocumentResponse upload(
            MultipartFile file,
            Authentication authentication
    ) {
        User owner = getAuthenticatedUser(authentication);

        // 1. Store the original PDF.
        String storageFilename = fileStorageService.store(file);

        // 2. Create the document record.
        Document document = new Document();

        document.setOwner(owner);
        document.setOriginalFilename(file.getOriginalFilename());
        document.setStorageFilename(storageFilename);
        document.setContentType("application/pdf");
        document.setFileSize(file.getSize());
        document.setChunkCount(0);
        document.setStatus(DocumentStatus.PROCESSING);

        Document savedDocument;

        try {
            savedDocument = documentRepository.saveAndFlush(document);

        } catch (RuntimeException exception) {

            // Clean up the stored file if initial database persistence fails.
            try {
                fileStorageService.delete(storageFilename);
            } catch (RuntimeException cleanupException) {
                exception.addSuppressed(cleanupException);
            }

            throw exception;
        }

        // 3. Process PDF through Python.
        try {
            ProcessPdfResponse processingResponse =
                    aiServiceClient.processPdf(file);

            // 4. Persist chunks, embeddings and READY status.
            ingestionPersistenceService.completeIngestion(
                    savedDocument.getId(),
                    processingResponse
            );

        } catch (Exception exception) {

            log.error(
                    "Document processing failed. Document ID: {}",
                    savedDocument.getId(),
                    exception
            );

            // 5. Mark the document as FAILED.
            savedDocument.setStatus(DocumentStatus.FAILED);
            savedDocument.setFailureReason(
                    "Document processing failed. Please try again."
            );

            try {
                documentRepository.saveAndFlush(savedDocument);

            } catch (RuntimeException statusException) {
                exception.addSuppressed(statusException);

                throw new IllegalStateException(
                        "Document processing failed and its failure status could not be saved.",
                        exception
                );
            }
        }

        // 6. Return the latest document state.
        Document updatedDocument = findOwnedDocument(
                savedDocument.getId(),
                owner.getId()
        );

        return DocumentResponse.from(updatedDocument);
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> getAllDocuments(
            Authentication authentication
    ) {
        User owner = getAuthenticatedUser(authentication);

        return documentRepository
                .findAllByOwner_IdOrderByCreatedAtDesc(owner.getId())
                .stream()
                .map(DocumentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public DocumentResponse getDocument(
            UUID documentId,
            Authentication authentication
    ) {
        User owner = getAuthenticatedUser(authentication);

        Document document = findOwnedDocument(
                documentId, owner.getId()
        );

        return DocumentResponse.from(document);
    }

    @Transactional(readOnly = true)
    public DocumentContent getDocumentContent(
            UUID documentId,
            Authentication authentication
    ) {
        User owner = getAuthenticatedUser(authentication);
        Document document = findOwnedDocument(documentId, owner.getId());

        return new DocumentContent(
                document.getOriginalFilename(),
                fileStorageService.read(document.getStorageFilename())
        );
    }

    @Transactional
    public void deleteDocument(
            UUID documentId,
            Authentication authentication
    ) {
        User owner = getAuthenticatedUser(authentication);

        Document document = findOwnedDocument(
                documentId, owner.getId()
        );

        // Delete physical file first.
        fileStorageService.delete(document.getStorageFilename());

        // Delete metadata after successful file deletion.
        documentRepository.delete(document);
    }

    private User getAuthenticatedUser(Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required."
            );
        }

        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authenticated user not found."
                ));
    }

    private Document findOwnedDocument(
            UUID documentId,
            UUID ownerId
    ) {
        return documentRepository
                .findByIdAndOwner_Id(documentId, ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Document not found."
                ));
    }
}

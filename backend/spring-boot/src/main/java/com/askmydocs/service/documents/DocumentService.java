package com.askmydocs.service.documents;

import com.askmydocs.dto.documents.DocumentResponse;
import com.askmydocs.entity.Document;
import com.askmydocs.entity.User;
import com.askmydocs.enums.DocumentStatus;
import com.askmydocs.repository.DocumentRepository;
import com.askmydocs.repository.UserRepository;

import lombok.RequiredArgsConstructor;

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

    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;

    @Transactional
    public DocumentResponse upload(
            MultipartFile file,
            Authentication authentication
    ) {
        User owner = getAuthenticatedUser(authentication);

        String storageFilename = fileStorageService.store(file);

        try {
            Document document = new Document();

            document.setOwner(owner);
            document.setOriginalFilename(file.getOriginalFilename());
            document.setStorageFilename(storageFilename);
            document.setContentType("application/pdf");
            document.setFileSize(file.getSize());
            document.setChunkCount(0);
            document.setStatus(DocumentStatus.PENDING);

            Document savedDocument = documentRepository.saveAndFlush(document);

            return DocumentResponse.from(savedDocument);

        } catch (RuntimeException exception) {

            // Compensate if database persistence fails.
            try {
                fileStorageService.delete(storageFilename);
            } catch (RuntimeException cleanupException) {
                exception.addSuppressed(cleanupException);
            }

            throw exception;
        }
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
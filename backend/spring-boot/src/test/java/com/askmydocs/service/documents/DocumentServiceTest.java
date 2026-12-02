package com.askmydocs.service.documents;

import com.askmydocs.entity.Document;
import com.askmydocs.entity.User;
import com.askmydocs.repository.DocumentRepository;
import com.askmydocs.repository.UserRepository;
import com.askmydocs.service.aiservice.AiServiceClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyString;

@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {

    private static final String EMAIL = "owner@example.com";
    private static final String STORAGE_FILENAME =
            "550e8400-e29b-41d4-a716-446655440000.pdf";

    @Mock
    private DocumentRepository documentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private FileStorageService fileStorageService;

    @Mock
    private AiServiceClient aiServiceClient;

    @Mock
    private DocumentIngestionPersistenceService ingestionPersistenceService;

    @Mock
    private User owner;

    @Mock
    private Document document;

    private DocumentService documentService;
    private Authentication authentication;
    private UUID documentId;
    private UUID ownerId;

    @BeforeEach
    void setUp() {
        documentService = new DocumentService(
                documentRepository,
                userRepository,
                fileStorageService,
                aiServiceClient,
                ingestionPersistenceService
        );
        authentication = new UsernamePasswordAuthenticationToken(
                EMAIL,
                "",
                List.of()
        );
        documentId = UUID.randomUUID();
        ownerId = UUID.randomUUID();
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(owner));
        when(owner.getId()).thenReturn(ownerId);
    }

    @Test
    void readsContentOnlyAfterResolvingDocumentForAuthenticatedOwner() {
        byte[] pdf = "%PDF-test".getBytes();
        when(documentRepository.findByIdAndOwner_Id(documentId, ownerId))
                .thenReturn(Optional.of(document));
        when(document.getOriginalFilename()).thenReturn("report.pdf");
        when(document.getStorageFilename()).thenReturn(STORAGE_FILENAME);
        when(fileStorageService.read(STORAGE_FILENAME)).thenReturn(pdf);

        DocumentContent content = documentService.getDocumentContent(
                documentId,
                authentication
        );

        assertEquals("report.pdf", content.originalFilename());
        assertArrayEquals(pdf, content.content());
        verify(documentRepository).findByIdAndOwner_Id(documentId, ownerId);
        verify(fileStorageService).read(STORAGE_FILENAME);
    }

    @Test
    void doesNotReadFileWhenDocumentIsNotOwnedByAuthenticatedUser() {
        when(documentRepository.findByIdAndOwner_Id(documentId, ownerId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> documentService.getDocumentContent(
                        documentId,
                        authentication
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(fileStorageService, never()).read(anyString());
    }
}

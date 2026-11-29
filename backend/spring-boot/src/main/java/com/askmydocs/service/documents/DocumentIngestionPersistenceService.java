
package com.askmydocs.service.documents;

import com.askmydocs.dto.aiservice.ProcessPdfResponse;
import com.askmydocs.entity.Document;
import com.askmydocs.enums.DocumentStatus;
import com.askmydocs.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DocumentIngestionPersistenceService {

    private final DocumentRepository documentRepository;
    private final DocumentChunkService documentChunkService;

    @Transactional
    public void completeIngestion(
            UUID documentId,
            ProcessPdfResponse response
    ) {
        if (response == null ||
                response.getTotalPages() == null ||
                response.getTotalPages() <= 0 ||
                response.getChunks() == null ||
                response.getChunks().isEmpty()) {

            throw new IllegalArgumentException(
                    "Python returned an invalid PDF processing response."
            );
        }

        if (response.getChunkCount() == null ||
                !response.getChunkCount().equals(response.getChunks().size())) {

            throw new IllegalArgumentException(
                    "Python returned an inconsistent chunk count."
            );
        }

        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new IllegalStateException(
                        "Document not found during ingestion."
                ));

        // Save chunks and their embeddings.
        documentChunkService.saveChunks(
                document,
                response.getChunks()
        );

        // Update document metadata.
        document.setTotalPages(response.getTotalPages());
        document.setChunkCount(response.getChunks().size());
        document.setFailureReason(null);
        document.setStatus(DocumentStatus.READY);

        documentRepository.save(document);
    }
}

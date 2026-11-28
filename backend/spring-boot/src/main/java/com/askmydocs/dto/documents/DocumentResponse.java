package com.askmydocs.dto.documents;

import com.askmydocs.entity.Document;
import com.askmydocs.enums.DocumentStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder
public class DocumentResponse {

    private UUID id;
    private String originalFilename;
    private String contentType;
    private Long fileSize;
    private Integer totalPages;
    private Integer chunkCount;
    private DocumentStatus status;
    private String failureReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static DocumentResponse from(Document document) {
        return DocumentResponse.builder()
                .id(document.getId())
                .originalFilename(document.getOriginalFilename())
                .contentType(document.getContentType())
                .fileSize(document.getFileSize())
                .totalPages(document.getTotalPages())
                .chunkCount(document.getChunkCount())
                .status(document.getStatus())
                .failureReason(document.getFailureReason())
                .createdAt(document.getCreatedAt())
                .updatedAt(document.getUpdatedAt())
                .build();
    }
}

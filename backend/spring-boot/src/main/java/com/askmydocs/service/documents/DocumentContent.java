package com.askmydocs.service.documents;

public record DocumentContent(
        String originalFilename,
        byte[] content
) {
}

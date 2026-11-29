
package com.askmydocs.service.documents;

import com.askmydocs.dto.aiservice.ChunkResponse;
import com.askmydocs.entity.Document;
import com.askmydocs.repository.DocumentChunkRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DocumentChunkService {

    private static final int EMBEDDING_DIMENSIONS = 384;

    private static final String INSERT_CHUNK_SQL = """
            INSERT INTO document_chunks (
                document_id,
                chunk_index,
                content,
                page_number,
                embedding
            )
            VALUES (?, ?, ?, ?, ?::vector)
            """;

    private final JdbcTemplate jdbcTemplate;
    private final DocumentChunkRepository documentChunkRepository;

    @Transactional
    public void saveChunks(
            Document document,
            List<ChunkResponse> chunks
    ) {
        if (document == null || document.getId() == null) {
            throw new IllegalArgumentException(
                    "A persisted document is required."
            );
        }

        if (chunks == null || chunks.isEmpty()) {
            throw new IllegalArgumentException(
                    "No chunks were returned for the document."
            );
        }

        UUID documentId = document.getId();

        validateChunks(chunks);

        // Remove previous chunks to support safe reprocessing.
        documentChunkRepository.deleteAllByDocument_Id(documentId);

        // Insert all chunks and their embeddings in batches.
        jdbcTemplate.batchUpdate(
                INSERT_CHUNK_SQL,
                new BatchPreparedStatementSetter() {

                    @Override
                    public void setValues(
                            PreparedStatement ps,
                            int index
                    ) throws SQLException {

                        ChunkResponse chunk = chunks.get(index);

                        ps.setObject(1, documentId);
                        ps.setInt(2, index);
                        ps.setString(3, chunk.getText());
                        ps.setInt(4, chunk.getPageNumber());
                        ps.setString(
                                5,
                                toVectorString(chunk.getEmbedding())
                        );
                    }

                    @Override
                    public int getBatchSize() {
                        return chunks.size();
                    }
                }
        );
    }

    private void validateChunks(List<ChunkResponse> chunks) {

        for (int i = 0; i < chunks.size(); i++) {

            ChunkResponse chunk = chunks.get(i);

            if (chunk == null) {
                throw new IllegalArgumentException(
                        "Chunk at index " + i + " is null."
                );
            }

            if (chunk.getText() == null || chunk.getText().isBlank()) {
                throw new IllegalArgumentException(
                        "Chunk text cannot be empty at index " + i + "."
                );
            }

            if (chunk.getPageNumber() == null ||
                    chunk.getPageNumber() <= 0) {
                throw new IllegalArgumentException(
                        "Invalid page number at chunk index " + i + "."
                );
            }

            List<Float> embedding = chunk.getEmbedding();

            if (embedding == null ||
                    embedding.size() != EMBEDDING_DIMENSIONS) {
                throw new IllegalArgumentException(
                        "Chunk at index " + i +
                                " must have exactly 384 embedding values."
                );
            }

            for (Float value : embedding) {

                if (value == null || !Float.isFinite(value)) {
                    throw new IllegalArgumentException(
                            "Invalid embedding value at chunk index " + i + "."
                    );
                }
            }
        }
    }

    private String toVectorString(List<Float> embedding) {

        return embedding.stream()
                .map(Object::toString)
                .collect(Collectors.joining(",", "[", "]"));
    }
}

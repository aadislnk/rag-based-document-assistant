package com.askmydocs.repository;

import com.askmydocs.dto.retrieval.ChunkSearchResult;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Array;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class VectorSearchRepository {

    private static final String SEARCH_ALL_SQL = """
            WITH query_embedding AS (
                SELECT ?::vector AS embedding
            )
            SELECT c.id AS chunk_id,
                   d.id AS document_id,
                   c.content,
                   c.page_number,
                   d.original_filename,
                   c.embedding <=> query_embedding.embedding AS cosine_distance
            FROM document_chunks c
            JOIN documents d ON d.id = c.document_id
            CROSS JOIN query_embedding
            WHERE d.owner_id = ?
              AND d.status = 'READY'
              AND (c.embedding <=> query_embedding.embedding) <= ?
            ORDER BY cosine_distance ASC, c.id ASC
            LIMIT ?
            """;

    private static final String SEARCH_SELECTED_SQL = """
            WITH query_embedding AS (
                SELECT ?::vector AS embedding
            )
            SELECT c.id AS chunk_id,
                   d.id AS document_id,
                   c.content,
                   c.page_number,
                   d.original_filename,
                   c.embedding <=> query_embedding.embedding AS cosine_distance
            FROM document_chunks c
            JOIN documents d ON d.id = c.document_id
            CROSS JOIN query_embedding
            WHERE d.owner_id = ?
              AND d.status = 'READY'
              AND d.id = ANY (?::uuid[])
              AND (c.embedding <=> query_embedding.embedding) <= ?
            ORDER BY cosine_distance ASC, c.id ASC
            LIMIT ?
            """;

    private final JdbcTemplate jdbcTemplate;

    public List<ChunkSearchResult> search(
            UUID ownerId,
            List<Float> questionEmbedding,
            List<UUID> selectedDocumentIds,
            double maxCosineDistance,
            int limit
    ) {
        String sql = selectedDocumentIds == null
                ? SEARCH_ALL_SQL
                : SEARCH_SELECTED_SQL;

        return jdbcTemplate.execute((ConnectionCallback<List<ChunkSearchResult>>) connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int parameterIndex = 1;
                statement.setString(
                        parameterIndex++,
                        toVectorString(questionEmbedding)
                );
                statement.setObject(parameterIndex++, ownerId);

                Array documentIdArray = null;
                try {
                    if (selectedDocumentIds != null) {
                        documentIdArray = connection.createArrayOf(
                                "uuid",
                                selectedDocumentIds.toArray()
                        );
                        statement.setArray(parameterIndex++, documentIdArray);
                    }

                    statement.setDouble(parameterIndex++, maxCosineDistance);
                    statement.setInt(parameterIndex, limit);

                    try (ResultSet resultSet = statement.executeQuery()) {
                        List<ChunkSearchResult> results = new ArrayList<>();
                        while (resultSet.next()) {
                            results.add(mapResult(resultSet));
                        }
                        return results;
                    }
                } finally {
                    if (documentIdArray != null) {
                        documentIdArray.free();
                    }
                }
            }
        });
    }

    private static ChunkSearchResult mapResult(ResultSet resultSet)
            throws SQLException {
        return new ChunkSearchResult(
                resultSet.getObject("chunk_id", UUID.class),
                resultSet.getObject("document_id", UUID.class),
                resultSet.getString("content"),
                resultSet.getInt("page_number"),
                resultSet.getString("original_filename"),
                resultSet.getDouble("cosine_distance")
        );
    }

    private static String toVectorString(List<Float> embedding) {
        return embedding.stream()
                .map(Object::toString)
                .collect(Collectors.joining(",", "[", "]"));
    }
}

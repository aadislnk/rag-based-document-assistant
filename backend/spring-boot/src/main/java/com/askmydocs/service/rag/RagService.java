package com.askmydocs.service.rag;

import com.askmydocs.dto.llm.LlmResponse;
import com.askmydocs.dto.rag.RagCitation;
import com.askmydocs.dto.rag.RagContext;
import com.askmydocs.dto.rag.RagResponse;
import com.askmydocs.service.llm.LlmClient;
import com.askmydocs.service.retrieval.VectorSearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RagService {

    private static final String NO_CONTEXT_ANSWER =
            "I couldn't find relevant information in your documents to answer this question.";

    private final VectorSearchService vectorSearchService;
    private final RagPromptBuilder promptBuilder;
    private final LlmClient llmClient;

    public RagResponse answerQuestion(
            Authentication authentication,
            String question,
            List<UUID> selectedDocumentIds
    ) {
        RagContext context = buildContext(
                authentication,
                question,
                selectedDocumentIds
        );

        if (!context.hasRelevantChunks()) {
            return new RagResponse(
                    question,
                    false,
                    NO_CONTEXT_ANSWER,
                    false,
                    List.of()
            );
        }

        RagPrompt prompt = promptBuilder.build(context);
        var llmResponse = llmClient.generate(
                prompt.systemInstruction(),
                prompt.userContent()
        );
        return new RagResponse(
                question,
                llmResponse.answerable(),
                llmResponse.answer(),
                true,
                resolveCitations(context, llmResponse)
        );
    }

    private static List<RagCitation> resolveCitations(
            RagContext context,
            LlmResponse llmResponse
    ) {
        if (!llmResponse.answerable()) {
            return List.of();
        }

        Map<String, RagContext.Chunk> chunksById = new LinkedHashMap<>();
        for (RagContext.Chunk chunk : context.chunks()) {
            chunksById.putIfAbsent(chunk.chunkId().toString(), chunk);
        }

        LinkedHashSet<String> requestedChunkIds =
                new LinkedHashSet<>(llmResponse.sourceChunkIds());

        return requestedChunkIds.stream()
                .map(chunksById::get)
                .filter(chunk -> chunk != null)
                .map(chunk -> new RagCitation(
                        chunk.chunkId(),
                        chunk.documentId(),
                        chunk.originalFilename(),
                        chunk.pageNumber()
                ))
                .toList();
    }

    public RagContext buildContext(
            Authentication authentication,
            String question,
            List<UUID> selectedDocumentIds
    ) {
        List<RagContext.Chunk> chunks = vectorSearchService.searchByQuestion(
                        authentication,
                        question,
                        selectedDocumentIds
                ).stream()
                .map(result -> new RagContext.Chunk(
                        result.chunkId(),
                        result.documentId(),
                        result.originalFilename(),
                        result.pageNumber(),
                        result.content()
                ))
                .toList();

        return new RagContext(question, chunks);
    }
}

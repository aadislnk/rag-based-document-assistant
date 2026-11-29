package com.askmydocs.dto.aiservice;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class ProcessPdfResponse {

    @JsonProperty("total_pages")
    private Integer totalPages;

    @JsonProperty("chunk_count")
    private Integer chunkCount;

    private List<ChunkResponse> chunks;
}

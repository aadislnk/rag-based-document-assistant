package com.askmydocs.dto.aiservice;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class ChunkResponse {

    @JsonProperty("page_number")
    private Integer pageNumber;

    private String text;
    private List<Float> embedding;
}

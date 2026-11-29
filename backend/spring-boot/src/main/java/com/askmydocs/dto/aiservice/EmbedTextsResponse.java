package com.askmydocs.dto.aiservice;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class EmbedTextsResponse {

    private Integer count;
    private Integer dimensions;
    private List<List<Float>> embeddings;
}

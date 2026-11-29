package com.askmydocs.dto.aiservice;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class EmbedTextsRequest {

    private List<String> texts;
}


package com.askmydocs.controller;

import com.askmydocs.dto.aiservice.EmbedTextsRequest;
import com.askmydocs.dto.aiservice.EmbedTextsResponse;
import com.askmydocs.dto.aiservice.ProcessPdfResponse;
import com.askmydocs.service.aiservice.AiServiceClient;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/test/ai")
public class AiServiceTestController {

    private final AiServiceClient aiServiceClient;

    public AiServiceTestController(AiServiceClient aiServiceClient) {
        this.aiServiceClient = aiServiceClient;
    }

    @PostMapping(
            value = "/process-pdf",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ProcessPdfResponse processPdf(
            @RequestParam("file") MultipartFile file
    ) throws IOException {
        return aiServiceClient.processPdf(file);
    }

    @PostMapping("/embed-texts")
    public EmbedTextsResponse embedTexts(
            @RequestBody EmbedTextsRequest request
    ) {
        return aiServiceClient.embedTexts(request.getTexts());
    }
}

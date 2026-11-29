package com.askmydocs.service.aiservice;

import com.askmydocs.dto.aiservice.EmbedTextsRequest;
import com.askmydocs.dto.aiservice.EmbedTextsResponse;
import com.askmydocs.dto.aiservice.ProcessPdfResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Service
public class AiServiceClient {

    private static final String API_KEY_HEADER = "X-API-Key";
    private static final String PDF_PROCESSING_PATH = "/api/ai/process-pdf";
    private static final String EMBED_TEXTS_PATH = "/api/ai/embed-texts";

    private final RestClient restClient;
    private final String apiKey;

    public AiServiceClient(
            RestClient aiServiceRestClient,
            @Value("${app.ai-service.api-key}") String apiKey
    ) {
        this.restClient = aiServiceRestClient;
        this.apiKey = apiKey;
    }

    public ProcessPdfResponse processPdf(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded PDF is null or empty.");
        }

        String originalFilename = file.getOriginalFilename();
        String filename = originalFilename == null || originalFilename.isBlank()
                ? "document.pdf"
                : originalFilename;

        ByteArrayResource resource = new ByteArrayResource(file.getBytes()) {
            @Override
            public String getFilename() {
                return filename;
            }
        };

        HttpHeaders partHeaders = new HttpHeaders();
        partHeaders.setContentType(MediaType.APPLICATION_PDF);
        partHeaders.setContentDisposition(
                ContentDisposition.formData().name("file").filename(filename).build()
        );

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new HttpEntity<>(resource, partHeaders));

        ProcessPdfResponse response = restClient.post()
                .uri(PDF_PROCESSING_PATH)
                .header(API_KEY_HEADER, apiKey)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(body)
                .retrieve()
                .body(ProcessPdfResponse.class);

        if (response == null || response.getChunks() == null) {
            throw new IllegalStateException(
                    "Python returned an invalid PDF processing response."
            );
        }
        return response;
    }

    public EmbedTextsResponse embedTexts(List<String> texts) {
        if (texts == null || texts.isEmpty()) {
            throw new IllegalArgumentException("Texts list cannot be empty.");
        }

        EmbedTextsRequest request = new EmbedTextsRequest();
        request.setTexts(texts);

        EmbedTextsResponse response = restClient.post()
                .uri(EMBED_TEXTS_PATH)
                .header(API_KEY_HEADER, apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(EmbedTextsResponse.class);

        if (response == null) {
            throw new IllegalStateException("Python returned an empty embedding response.");
        }
        return response;
    }
}

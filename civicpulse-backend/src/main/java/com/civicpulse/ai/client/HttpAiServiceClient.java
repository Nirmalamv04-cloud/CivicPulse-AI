package com.civicpulse.ai.client;

import com.civicpulse.ai.dto.AiClassificationRequest;
import com.civicpulse.ai.dto.AiClassificationResponse;
import com.civicpulse.ai.dto.AiDuplicateRequest;
import com.civicpulse.ai.dto.AiDuplicateResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** REST implementation. Timeouts come from the "aiRestClient" bean (civicpulse.ai.*-timeout). */
@Component
public class HttpAiServiceClient implements AiServiceClient {

    private static final String CLASSIFY_PATH = "/api/v1/classify";
    private static final String DUPLICATES_PATH = "/api/v1/duplicates";

    private final RestClient restClient;

    public HttpAiServiceClient(@Qualifier("aiRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public AiClassificationResponse classify(AiClassificationRequest request) {
        return post(CLASSIFY_PATH, request, AiClassificationResponse.class);
    }

    @Override
    public AiDuplicateResponse findDuplicates(AiDuplicateRequest request) {
        return post(DUPLICATES_PATH, request, AiDuplicateResponse.class);
    }

    private <T> T post(String path, Object body, Class<T> responseType) {
        try {
            T response = restClient.post()
                    .uri(path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(responseType);
            if (response == null) {
                throw new AiServiceException("AI service returned an empty response for " + path);
            }
            return response;
        } catch (RestClientException ex) {
            throw new AiServiceException("AI service call to " + path + " failed: " + ex.getClass().getSimpleName(), ex);
        }
    }
}

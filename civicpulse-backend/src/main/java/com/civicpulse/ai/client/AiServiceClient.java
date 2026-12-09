package com.civicpulse.ai.client;

import com.civicpulse.ai.dto.AiClassificationRequest;
import com.civicpulse.ai.dto.AiClassificationResponse;
import com.civicpulse.ai.dto.AiDuplicateRequest;
import com.civicpulse.ai.dto.AiDuplicateResponse;

/** Abstraction over the Python FastAPI service so it can be mocked, replaced or versioned. */
public interface AiServiceClient {

    /** Category, priority and recommended department for a complaint. */
    AiClassificationResponse classify(AiClassificationRequest request) throws AiServiceException;

    /** Which candidates look like duplicates of the given complaint. */
    AiDuplicateResponse findDuplicates(AiDuplicateRequest request) throws AiServiceException;
}

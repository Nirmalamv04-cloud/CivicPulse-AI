package com.civicpulse.ai.client;

/** The AI service was unreachable, timed out, or returned an unusable answer. Never shown to end users. */
public class AiServiceException extends RuntimeException {

    public AiServiceException(String message) {
        super(message);
    }

    public AiServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}

package com.askmydocs.exceptions;

public class LlmException extends RuntimeException {

    public enum Failure {
        NOT_CONFIGURED,
        TIMEOUT,
        RATE_LIMITED,
        PROVIDER_FAILURE,
        EMPTY_RESPONSE,
        INVALID_RESPONSE
    }

    private final Failure failure;

    public LlmException(Failure failure, String message) {
        super(message);
        this.failure = failure;
    }

    public LlmException(
            Failure failure,
            String message,
            Throwable cause
    ) {
        super(message, cause);
        this.failure = failure;
    }

    public Failure getFailure() {
        return failure;
    }
}

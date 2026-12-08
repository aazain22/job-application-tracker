package com.jobtracker.common;

/** AI matching is off on this server, or the model failed. Becomes a 503 response. */
public class AiUnavailableException extends RuntimeException {

    public AiUnavailableException(String message) {
        super(message);
    }
}

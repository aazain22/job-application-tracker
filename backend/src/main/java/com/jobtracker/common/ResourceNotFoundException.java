package com.jobtracker.common;

/** Thrown when a requested record does not exist. Turned into a 404 by GlobalExceptionHandler. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}

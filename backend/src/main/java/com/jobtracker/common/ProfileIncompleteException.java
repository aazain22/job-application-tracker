package com.jobtracker.common;

/** The user must fill in their profile first. Becomes a 400 response. */
public class ProfileIncompleteException extends RuntimeException {

    public ProfileIncompleteException(String message) {
        super(message);
    }
}

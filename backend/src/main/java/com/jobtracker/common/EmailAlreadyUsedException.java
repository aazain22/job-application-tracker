package com.jobtracker.common;

/** Sign-up with an email that already has an account. Turned into a 409 by GlobalExceptionHandler. */
public class EmailAlreadyUsedException extends RuntimeException {

    public EmailAlreadyUsedException() {
        super("An account with this email already exists");
    }
}

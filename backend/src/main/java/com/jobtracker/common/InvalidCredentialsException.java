package com.jobtracker.common;

/** Wrong email or password at login. Turned into a 401 by GlobalExceptionHandler. */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Invalid email or password");
    }
}

package com.jobtracker.common;

/** The job site can't be reached, returned an error, or isn't configured. Becomes a 503 response. */
public class JobSearchUnavailableException extends RuntimeException {

    public JobSearchUnavailableException(String message) {
        super(message);
    }
}

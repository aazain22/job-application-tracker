package com.jobtracker.common;

/** The user has used all of today's AI analyses. Becomes a 429 response. */
public class DailyLimitExceededException extends RuntimeException {

    public DailyLimitExceededException(String message) {
        super(message);
    }
}

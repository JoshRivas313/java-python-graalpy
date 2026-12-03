package com.databridge.exception;

/** Temporary unavailability (HTTP 503): runtime starting or busy. Safe to retry later. */
public class RuntimeUnavailableException extends RuntimeException {
    private final String code;
    private final int retryAfterSeconds;

    public RuntimeUnavailableException(String code, String detail, int retryAfterSeconds) {
        super(detail);
        this.code = code;
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public String code() {
        return code;
    }

    public int retryAfterSeconds() {
        return retryAfterSeconds;
    }
}

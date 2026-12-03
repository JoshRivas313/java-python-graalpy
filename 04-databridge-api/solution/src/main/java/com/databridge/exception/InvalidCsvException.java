package com.databridge.exception;

/** Client error: the uploaded CSV cannot be processed. Carries a stable error code. */
public class InvalidCsvException extends RuntimeException {
    private final String code;

    public InvalidCsvException(String code, String detail) {
        super(detail);
        this.code = code;
    }

    public String code() {
        return code;
    }
}

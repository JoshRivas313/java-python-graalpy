package com.databridge.exception;

/** The uploaded part declares a content type that is not accepted (HTTP 415). */
public class UnsupportedFileTypeException extends RuntimeException {
    public UnsupportedFileTypeException(String detail) {
        super(detail);
    }
}

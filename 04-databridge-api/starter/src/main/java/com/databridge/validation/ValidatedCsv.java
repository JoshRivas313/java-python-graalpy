package com.databridge.validation;

/** A CSV that passed the Java-side checks: decoded text plus a safe display name. */
public record ValidatedCsv(String content, String safeFileName) {
}

package com.databridge.exception;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Failure inside Python. Unexpected ones become HTTP 500; the message is logged, never returned. */
public class PythonExecutionException extends RuntimeException {

    /** Python's InvalidCsvError uses the message "CODE|detail" (see csv_processor.py). */
    private static final Pattern INVALID_CSV = Pattern.compile("InvalidCsvError: ([A-Z_]+)\\|(.*)", Pattern.DOTALL);

    public PythonExecutionException(String message, Throwable cause) {
        super(message, cause);
    }

    /** The expected, client-caused Python error (bad CSV structure), if this is one. */
    public Optional<InvalidCsvException> asInvalidCsv() {
        Matcher m = INVALID_CSV.matcher(String.valueOf(getMessage()));
        return m.matches() ? Optional.of(new InvalidCsvException(m.group(1), m.group(2).strip())) : Optional.empty();
    }
}

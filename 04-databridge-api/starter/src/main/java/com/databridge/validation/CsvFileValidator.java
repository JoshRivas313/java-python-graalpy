package com.databridge.validation;

import com.databridge.config.DataBridgeProperties;
import com.databridge.exception.InvalidCsvException;
import com.databridge.exception.UnsupportedFileTypeException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * Cheap checks done in Java before Python runs. Neither the extension nor the declared
 * content type is trusted: the bytes are inspected.
 */
@Component
public class CsvFileValidator {

    static final Set<String> ACCEPTED_TYPES = Set.of(
            "text/csv", "application/csv", "application/vnd.ms-excel", "application/octet-stream");

    private final DataBridgeProperties.Csv limits;

    public CsvFileValidator(DataBridgeProperties properties) {
        this.limits = properties.csv();
    }

    public ValidatedCsv validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidCsvException("EMPTY_FILE", "The uploaded file is empty");
        }
        checkDeclaredType(file.getContentType());
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return validate(bytes, file.getOriginalFilename());
    }

    /** Exposed for unit tests: validation on raw bytes. */
    public ValidatedCsv validate(byte[] bytes, String originalFileName) {
        if (bytes.length == 0) {
            throw new InvalidCsvException("EMPTY_FILE", "The uploaded file is empty");
        }
        String text = decodeUtf8(bytes);
        if (text.isBlank()) {
            throw new InvalidCsvException("EMPTY_FILE", "The uploaded file has no content");
        }
        checkShape(text);
        return new ValidatedCsv(text, sanitizeFileName(originalFileName));
    }

    private void checkDeclaredType(String declared) {
        if (declared == null || declared.isBlank()) {
            return;
        }
        String base;
        try {
            MediaType type = MediaType.parseMediaType(declared);
            base = (type.getType() + "/" + type.getSubtype()).toLowerCase(Locale.ROOT);
        } catch (IllegalArgumentException e) {
            throw new UnsupportedFileTypeException("The file part has an invalid content type");
        }
        if (!ACCEPTED_TYPES.contains(base)) {
            throw new UnsupportedFileTypeException("The file part must be a CSV (text/csv)");
        }
    }

    private static String decodeUtf8(byte[] bytes) {
        try {
            String text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString();
            return text.startsWith("﻿") ? text.substring(1) : text;
        } catch (CharacterCodingException e) {
            throw new InvalidCsvException("INVALID_CSV_STRUCTURE", "The file must be UTF-8 text");
        }
    }

    private void checkShape(String text) {
        int rows = 0;
        int lineLength = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            // TODO 3 (validation): reject binary content. A NUL character (c == 0) means the file is
            // not text: throw new InvalidCsvException("INVALID_CSV_STRUCTURE", "The file contains binary data")
            if (c == '\n') {
                rows++;
                lineLength = 0;
            } else if (++lineLength > limits.maxLineLength()) {
                throw new InvalidCsvException("INVALID_CSV_STRUCTURE", "A line is longer than the allowed maximum");
            }
        }
        if (rows > limits.maxRows()) {
            throw new InvalidCsvException("INVALID_CSV_STRUCTURE", "The file has more rows than the allowed maximum");
        }
    }

    /** Keeps only the last path segment and a safe character set; never used in headers. */
    public static String sanitizeFileName(String original) {
        if (original == null) {
            return "upload.csv";
        }
        String name = original.substring(Math.max(original.lastIndexOf('/'), original.lastIndexOf('\\')) + 1);
        name = name.replaceAll("[^A-Za-z0-9._ -]", "_");
        if (name.length() > 100) {
            name = name.substring(0, 100);
        }
        return name.isBlank() ? "upload.csv" : name;
    }
}

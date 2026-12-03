package com.databridge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.databridge.config.DataBridgeProperties;
import com.databridge.exception.InvalidCsvException;
import com.databridge.exception.UnsupportedFileTypeException;
import com.databridge.validation.CsvFileValidator;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class CsvFileValidatorTest {
    private final CsvFileValidator validator = new CsvFileValidator(
            new DataBridgeProperties(null, new DataBridgeProperties.Csv(5, 50), null));

    private static byte[] utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    private String codeOf(Runnable action) {
        try {
            action.run();
        } catch (InvalidCsvException e) {
            return e.code();
        }
        return null;
    }

    @Test
    void acceptsAndDecodesUtf8WithBom() {
        var csv = validator.validate(utf8("﻿product,quantity,price\nA,1,2\n"), "s.csv");
        assertThat(csv.content()).startsWith("product");
    }

    @Test
    void emptyAndBlankAreEmptyFile() {
        assertThat(codeOf(() -> validator.validate(new byte[0], "e.csv"))).isEqualTo("EMPTY_FILE");
        assertThat(codeOf(() -> validator.validate(utf8("  \n \n"), "e.csv"))).isEqualTo("EMPTY_FILE");
        assertThat(codeOf(() -> validator.validate(new MockMultipartFile("file", "e.csv", "text/csv", new byte[0])))).isEqualTo("EMPTY_FILE");
    }

    @Test
    void rejectsInvalidUtf8AndNulBytes() {
        assertThat(codeOf(() -> validator.validate(new byte[] {(byte) 0xc3, 0x28}, "x.csv"))).isEqualTo("INVALID_CSV_STRUCTURE");
        assertThat(codeOf(() -> validator.validate(new byte[] {'a', 0, 'b'}, "x.csv"))).isEqualTo("INVALID_CSV_STRUCTURE");
    }

    @Test
    void enforcesRowAndLineLimits() {
        assertThat(codeOf(() -> validator.validate(utf8("a\n".repeat(6)), "x.csv"))).isEqualTo("INVALID_CSV_STRUCTURE");
        assertThat(codeOf(() -> validator.validate(utf8("a".repeat(51)), "x.csv"))).isEqualTo("INVALID_CSV_STRUCTURE");
        assertThat(validator.validate(utf8("a\n".repeat(5)), "x.csv")).isNotNull();
    }

    @Test
    void checksDeclaredContentTypeButDoesNotTrustIt() {
        assertThat(validator.validate(new MockMultipartFile("file", "a.csv", "text/csv; charset=utf-8", utf8("p,q,r\n1,2,3\n")))).isNotNull();
        assertThat(validator.validate(new MockMultipartFile("file", "a.csv", null, utf8("p,q,r\n1,2,3\n")))).isNotNull();
        assertThatThrownBy(() -> validator.validate(new MockMultipartFile("file", "a.csv", "application/pdf", utf8("p\n1\n"))))
                .isInstanceOf(UnsupportedFileTypeException.class);
        // declared as CSV but binary: caught by the content check
        assertThat(codeOf(() -> validator.validate(new MockMultipartFile("file", "a.csv", "text/csv", new byte[] {1, 0, 2})))).isEqualTo("INVALID_CSV_STRUCTURE");
    }

    @Test
    void sanitizesFileNames() {
        assertThat(CsvFileValidator.sanitizeFileName("..\\..\\evil\";x.csv")).isEqualTo("evil__x.csv");
        assertThat(CsvFileValidator.sanitizeFileName("/etc/passwd")).isEqualTo("passwd");
        assertThat(CsvFileValidator.sanitizeFileName(null)).isEqualTo("upload.csv");
        assertThat(CsvFileValidator.sanitizeFileName("a\r\nb.csv")).doesNotContain("\r", "\n");
        assertThat(CsvFileValidator.sanitizeFileName("x".repeat(300)).length()).isEqualTo(100);
    }
}

package com.databridge.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

/** Documentation-only schema of the RFC 9457 error body (the real one is Spring's ProblemDetail). */
@Schema(name = "Problem", description = "RFC 9457 problem details, application/problem+json")
public record ProblemResponse(
        @Schema(example = "urn:databridge:problem:invalid-csv-structure") String type,
        @Schema(example = "Invalid CSV") String title,
        @Schema(example = "400") int status,
        @Schema(example = "Required columns are missing: price") String detail,
        @Schema(example = "/api/v1/csv-analyses") String instance,
        @Schema(example = "INVALID_CSV_STRUCTURE",
                description = "Stable code: EMPTY_FILE, MISSING_FILE_PART, INVALID_CSV_STRUCTURE, FILE_TOO_LARGE, "
                        + "UNSUPPORTED_MEDIA_TYPE, NOT_ACCEPTABLE, PYTHON_EXECUTION_ERROR, INTERNAL_ERROR, "
                        + "RUNTIME_UNAVAILABLE, RUNTIME_BUSY") String code) {
}

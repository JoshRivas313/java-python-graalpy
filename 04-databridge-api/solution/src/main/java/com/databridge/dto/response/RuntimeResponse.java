package com.databridge.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record RuntimeResponse(
        @Schema(example = "graalpy") String implementation,
        @Schema(example = "3.13.14") String pythonVersion,
        @Schema(example = "3.0.3") String pandasVersion,
        @Schema(example = "22.0.1") String javaVersion,
        @Schema(example = "35704") long javaPid,
        @Schema(example = "35704") long pythonPid,
        @Schema(description = "true when Java and Python report the same process id") boolean embedded) {
}

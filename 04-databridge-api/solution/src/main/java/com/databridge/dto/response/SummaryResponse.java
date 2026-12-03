package com.databridge.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record SummaryResponse(
        @Schema(example = "6") int originalRows,
        @Schema(example = "3") int validRows,
        @Schema(example = "3", description = "originalRows - validRows (duplicates + invalid)") int removedRows) {
}

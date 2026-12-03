package com.databridge.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record QualityResponse(
        @Schema(example = "1", description = "Rows identical to an earlier row (first one is kept)") int duplicateRows,
        @Schema(example = "2", description = "Non-duplicate rows with an empty product or a bad quantity/price") int invalidRows) {
}

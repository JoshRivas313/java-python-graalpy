package com.databridge.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record AnalyticsResponse(
        @Schema(example = "5325.0") double totalSales,
        @Schema(example = "1775.0", description = "0.0 when there are no valid rows") double averageSale,
        @Schema(example = "Laptop", nullable = true, description = "Highest accumulated amount; null when there are no valid rows")
        String topProduct) {
}

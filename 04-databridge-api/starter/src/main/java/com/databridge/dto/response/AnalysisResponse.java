package com.databridge.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record AnalysisResponse(
        @Schema(example = "sales-dirty.csv", description = "Sanitized echo of the uploaded file name") String fileName,
        SummaryResponse summary,
        QualityResponse quality,
        AnalyticsResponse analytics) {
}

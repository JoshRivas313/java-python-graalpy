package com.databridge.service;

import com.databridge.dto.response.AnalysisResponse;
import com.databridge.dto.response.AnalyticsResponse;
import com.databridge.dto.response.QualityResponse;
import com.databridge.dto.response.SummaryResponse;
import com.databridge.exception.PythonExecutionException;
import com.databridge.runtime.GraalPyExecutor;
import com.databridge.validation.ValidatedCsv;
import org.graalvm.polyglot.Value;
import org.springframework.stereotype.Service;

@Service
public class CsvAnalysisService {
    private final GraalPyExecutor python;

    public CsvAnalysisService(GraalPyExecutor python) {
        this.python = python;
    }

    public AnalysisResponse analyze(ValidatedCsv csv) {
        try {
            // The CSV travels as a plain string argument: it is data, never code.
            return python.invoke("csv_analyzer", "analyze",
                    result -> toResponse(csv.safeFileName(), result), csv.content());
        } catch (PythonExecutionException e) {
            throw e.asInvalidCsv().<RuntimeException>map(invalid -> invalid).orElse(e);
        }
    }

    /** Runs on the Python worker thread: Value must not escape. */
    private static AnalysisResponse toResponse(String fileName, Value result) {
        Value summary = result.getHashValue("summary");
        Value quality = result.getHashValue("quality");
        Value analytics = result.getHashValue("analytics");
        Value top = analytics.getHashValue("topProduct");
        return new AnalysisResponse(fileName,
                new SummaryResponse(summary.getHashValue("originalRows").asInt(),
                        summary.getHashValue("validRows").asInt(),
                        summary.getHashValue("removedRows").asInt()),
                new QualityResponse(quality.getHashValue("duplicateRows").asInt(),
                        quality.getHashValue("invalidRows").asInt()),
                new AnalyticsResponse(analytics.getHashValue("totalSales").asDouble(),
                        analytics.getHashValue("averageSale").asDouble(),
                        top.isNull() ? null : top.asString()));
    }
}

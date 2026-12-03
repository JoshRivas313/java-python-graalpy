package com.databridge.controller;

import com.databridge.dto.response.AnalysisResponse;
import com.databridge.dto.response.ProblemResponse;
import com.databridge.service.CsvAnalysisService;
import com.databridge.validation.CsvFileValidator;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/csv-analyses")
@Tag(name = "csv-analyses")
public class CsvAnalysisController {
    private final CsvFileValidator validator;
    private final CsvAnalysisService service;

    public CsvAnalysisController(CsvFileValidator validator, CsvAnalysisService service) {
        this.validator = validator;
        this.service = service;
    }

    @Operation(summary = "Analyze a sales CSV",
            description = "Synchronous. Required columns: product, quantity, price. Max 10 MiB, UTF-8. "
                    + "Nothing is stored; repeating the request gives an equivalent result.")
    @ApiResponse(responseCode = "200", description = "Analysis result")
    @ApiResponse(responseCode = "400", description = "Missing/empty file or wrong CSV structure",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "406", description = "Accept does not include application/json",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "413", description = "File larger than 10 MiB",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "415", description = "Request is not multipart/form-data, or the file part type is not CSV",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "500", description = "Unexpected error",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "503", description = "Runtime starting or busy; retry after the Retry-After header",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemResponse.class)))
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public AnalysisResponse analyze(@RequestPart("file") MultipartFile file) {
        return service.analyze(validator.validate(file));
    }
}

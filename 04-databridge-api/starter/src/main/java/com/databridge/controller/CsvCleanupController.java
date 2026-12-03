package com.databridge.controller;

import com.databridge.dto.response.ProblemResponse;
import com.databridge.service.CsvCleanupService;
import com.databridge.validation.CsvFileValidator;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.nio.charset.StandardCharsets;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/csv-cleanups")
@Tag(name = "csv-cleanups")
public class CsvCleanupController {
    /** Fixed on purpose: the download name never comes from user input. */
    static final String DOWNLOAD_NAME = "sales-cleaned.csv";
    static final MediaType TEXT_CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final CsvFileValidator validator;
    private final CsvCleanupService service;

    public CsvCleanupController(CsvFileValidator validator, CsvCleanupService service) {
        this.validator = validator;
        this.service = service;
    }

    @Operation(summary = "Clean a sales CSV",
            description = "Same rules as csv-analyses. Returns product,quantity,price,amount for valid rows. "
                    + "Cells starting with = + - @ are prefixed with ' to avoid spreadsheet formula injection.")
    @ApiResponse(responseCode = "200", description = "Cleaned CSV", content = @Content(mediaType = "text/csv",
            schema = @Schema(type = "string", example = "product,quantity,price,amount\nLaptop,2,2500,5000\n")))
    @ApiResponse(responseCode = "400", description = "Missing/empty file or wrong CSV structure",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "406", description = "Accept does not include text/csv",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "413", description = "File larger than 10 MiB",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "415", description = "Request is not multipart/form-data, or the file part type is not CSV",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "500", description = "Unexpected error",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "503", description = "Runtime starting or busy; retry after the Retry-After header",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemResponse.class)))
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = "text/csv")
    public ResponseEntity<byte[]> clean(@RequestPart("file") MultipartFile file) {
        String csv = service.clean(validator.validate(file));
        return ResponseEntity.ok()
                .contentType(TEXT_CSV)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(DOWNLOAD_NAME).build().toString())
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }
}

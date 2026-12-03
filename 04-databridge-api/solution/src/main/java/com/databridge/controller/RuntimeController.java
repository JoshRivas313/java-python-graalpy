package com.databridge.controller;

import com.databridge.dto.response.ProblemResponse;
import com.databridge.dto.response.RuntimeResponse;
import com.databridge.service.RuntimeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/runtime")
@Tag(name = "runtime")
public class RuntimeController {
    private final RuntimeService service;

    public RuntimeController(RuntimeService service) {
        this.service = service;
    }

    @Operation(summary = "Live runtime information",
            description = "Read from the running interpreter. Educational endpoint: it exposes process ids, "
                    + "so keep it local or protect it before any wider exposure.")
    @ApiResponse(responseCode = "200", description = "Runtime information")
    @ApiResponse(responseCode = "406", description = "Accept does not include application/json",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "503", description = "Runtime starting or busy; retry after the Retry-After header",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemResponse.class)))
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public RuntimeResponse runtime() {
        return service.describe();
    }
}

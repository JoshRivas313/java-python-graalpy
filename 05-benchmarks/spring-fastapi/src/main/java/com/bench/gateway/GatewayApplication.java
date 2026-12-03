package com.bench.gateway;

import java.io.IOException;
import java.net.http.HttpClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

/**
 * Scenario C: Spring Boot receives the same multipart request as DataBridge and forwards the CSV
 * over HTTP to FastAPI. Deliberately minimal: no validation, so it measures the extra hop, not features.
 */
@SpringBootApplication
public class GatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }

    /** One shared HttpClient: connections to FastAPI are kept alive and reused. */
    @Bean
    RestClient fastApi(@Value("${fastapi.base-url}") String baseUrl) {
        return RestClient.builder().baseUrl(baseUrl)
                .requestFactory(new JdkClientHttpRequestFactory(HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build()))
                .build();
    }

    @RestController
    @RequestMapping("/api/v1/csv-analyses")
    static class AnalysisController {
        private final RestClient fastApi;

        AnalysisController(RestClient fastApi) {
            this.fastApi = fastApi;
        }

        @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
        String analyze(@RequestPart("file") MultipartFile file) throws IOException {
            return fastApi.post().uri("/analyses").contentType(MediaType.parseMediaType("text/csv"))
                    .body(file.getBytes()).retrieve().body(String.class);
        }
    }
}

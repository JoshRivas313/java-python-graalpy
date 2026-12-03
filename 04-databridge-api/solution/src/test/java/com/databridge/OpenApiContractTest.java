package com.databridge;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/** The published contract must describe what the other tests prove the API really does. */
class OpenApiContractTest extends AbstractApiTest {

    private JsonNode spec() throws Exception {
        ResponseEntity<String> r = get("/v3/api-docs", null);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        return new ObjectMapper().readTree(r.getBody());
    }

    @Test
    void declaresExactlyTheThreeVersionedOperations() throws Exception {
        JsonNode paths = spec().get("paths");
        assertThat(paths.fieldNames()).toIterable().containsExactlyInAnyOrder(
                "/api/v1/csv-analyses", "/api/v1/csv-cleanups", "/api/v1/runtime");
        assertThat(paths.get("/api/v1/csv-analyses").fieldNames()).toIterable().containsExactly("post");
        assertThat(paths.get("/api/v1/csv-cleanups").fieldNames()).toIterable().containsExactly("post");
        assertThat(paths.get("/api/v1/runtime").fieldNames()).toIterable().containsExactly("get");
    }

    @Test
    void multipartAndMediaTypesMatchTheImplementation() throws Exception {
        JsonNode analyses = spec().at("/paths/~1api~1v1~1csv-analyses/post");
        assertThat(analyses.at("/requestBody/content").fieldNames()).toIterable().containsExactly("multipart/form-data");
        assertThat(analyses.at("/responses/200/content").fieldNames()).toIterable().containsExactly("application/json");

        JsonNode cleanups = spec().at("/paths/~1api~1v1~1csv-cleanups/post");
        assertThat(cleanups.at("/responses/200/content").fieldNames()).toIterable().containsExactly("text/csv");

        String multipartSchema = analyses.at("/requestBody/content/multipart~1form-data/schema").toString();
        assertThat(multipartSchema).contains("file").contains("binary");
    }

    @Test
    void documentsTheErrorStatusesTheTestsExercise() throws Exception {
        for (String path : new String[] {"csv-analyses", "csv-cleanups"}) {
            JsonNode responses = spec().at("/paths/~1api~1v1~1" + path + "/post/responses");
            assertThat(responses.fieldNames()).toIterable().contains("200", "400", "406", "413", "415", "500", "503");
            assertThat(responses.at("/400/content").fieldNames()).toIterable().containsExactly("application/problem+json");
        }
        JsonNode runtime = spec().at("/paths/~1api~1v1~1runtime/get/responses");
        assertThat(runtime.fieldNames()).toIterable().contains("200", "406", "503");
    }

    @Test
    void swaggerUiIsServed() throws Exception {
        ResponseEntity<String> r = get("/swagger-ui/index.html", "text/html");
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}

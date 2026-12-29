package com.databridge;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

class ApiContractTest extends AbstractApiTest {
    static final String ANALYSES = "/api/v1/csv-analyses";
    static final String CLEANUPS = "/api/v1/csv-cleanups";
    static final ObjectMapper JSON = new ObjectMapper();

    private JsonNode json(ResponseEntity<String> response) throws Exception {
        return JSON.readTree(response.getBody());
    }

    private void assertProblem(ResponseEntity<String> r, HttpStatus status, String code) throws Exception {
        assertThat(r.getStatusCode()).isEqualTo(status);
        assertThat(r.getHeaders().getContentType().toString()).startsWith("application/problem+json");
        JsonNode body = json(r);
        assertThat(body.get("status").asInt()).isEqualTo(status.value());
        assertThat(body.get("code").asText()).isEqualTo(code);
        assertThat(body.get("title").asText()).isNotBlank();
        assertThat(body.get("instance").asText()).startsWith("/");
        // nothing internal leaks
        assertThat(r.getBody()).doesNotContain("Traceback", "csv_processor", "python-env", "com.databridge",
                "\\\\", "Exception", ".py");
    }

    // ---- runtime ---------------------------------------------------------------------------------

    @Test
    void runtimeComesFromTheRealEmbeddedInterpreter() throws Exception {
        ResponseEntity<String> r = get("/api/v1/runtime", "application/json");
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode body = json(r);
        assertThat(body.get("implementation").asText()).isEqualTo("graalpy");
        assertThat(body.get("pandasVersion").asText()).isEqualTo("3.0.3");
        assertThat(body.get("pythonVersion").asText()).startsWith("3.13");
        assertThat(body.get("embedded").asBoolean()).isTrue();
        // the test JVM *is* the application process
        assertThat(body.get("javaPid").asLong()).isEqualTo(ProcessHandle.current().pid());
        assertThat(body.get("pythonPid").asLong()).isEqualTo(ProcessHandle.current().pid());
        assertThat(body.fieldNames()).toIterable().containsExactlyInAnyOrder(
                "implementation", "pythonVersion", "pandasVersion", "javaVersion", "javaPid", "pythonPid", "embedded");
    }

    @Test
    void everyResponseCarriesRequestIdAndNoStoreAndNoSession() throws Exception {
        ResponseEntity<String> generated = get("/api/v1/runtime", null);
        assertThat(generated.getHeaders().getFirst("X-Request-ID")).isNotBlank();
        assertThat(generated.getHeaders().getCacheControl()).isEqualTo("no-store");
        assertThat(generated.getHeaders().get(HttpHeaders.SET_COOKIE)).isNull();

        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Request-ID", "workshop-123");
        ResponseEntity<String> echoed = http.exchange("/api/v1/runtime", HttpMethod.GET, new HttpEntity<>(headers), String.class);
        assertThat(echoed.getHeaders().getFirst("X-Request-ID")).isEqualTo("workshop-123");

        headers.set("X-Request-ID", "bad id\twith spaces");
        ResponseEntity<String> replaced = http.exchange("/api/v1/runtime", HttpMethod.GET, new HttpEntity<>(headers), String.class);
        assertThat(replaced.getHeaders().getFirst("X-Request-ID")).doesNotContain(" ");
    }

    @Test
    void runtimeRejectsUnavailableRepresentation() throws Exception {
        assertProblem(get("/api/v1/runtime", "application/xml"), HttpStatus.NOT_ACCEPTABLE, "NOT_ACCEPTABLE");
    }

    // ---- analysis --------------------------------------------------------------------------------

    @Test
    void illustrativeDatasetProducesTheExpectedNumbers() throws Exception {
        ResponseEntity<String> r = upload(ANALYSES, "sales-dirty.csv", dataset("sales-dirty.csv"), "text/csv", "application/json");
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r.getHeaders().getContentType().toString()).startsWith("application/json");
        JsonNode b = json(r);
        assertThat(b.get("fileName").asText()).isEqualTo("sales-dirty.csv");
        assertThat(b.at("/summary/originalRows").asInt()).isEqualTo(6);
        assertThat(b.at("/summary/validRows").asInt()).isEqualTo(3);
        assertThat(b.at("/summary/removedRows").asInt()).isEqualTo(3);
        assertThat(b.at("/quality/duplicateRows").asInt()).isEqualTo(1);
        assertThat(b.at("/quality/invalidRows").asInt()).isEqualTo(2);
        assertThat(b.at("/analytics/totalSales").asDouble()).isEqualTo(5325.0);
        assertThat(b.at("/analytics/averageSale").asDouble()).isEqualTo(1775.0);
        assertThat(b.at("/analytics/topProduct").asText()).isEqualTo("Laptop");
    }

    @Test
    void repeatingTheSameRequestGivesTheSameBody() throws Exception {
        byte[] csv = dataset("sales-dirty.csv");
        String first = upload(ANALYSES, "a.csv", csv, "text/csv", null).getBody();
        String second = upload(ANALYSES, "a.csv", csv, "text/csv", null).getBody();
        assertThat(second).isEqualTo(first);
    }

    @Test
    void negativeValuesAreInvalidRows() throws Exception {
        JsonNode b = json(upload(ANALYSES, "n.csv", dataset("sales-negative.csv"), "text/csv", null));
        assertThat(b.at("/summary/validRows").asInt()).isEqualTo(1);
        assertThat(b.at("/quality/invalidRows").asInt()).isEqualTo(2);
        assertThat(b.at("/analytics/totalSales").asDouble()).isEqualTo(75.0);
    }

    @Test
    void hugeValuesAreInvalidRowsInsteadOfOverflowing() throws Exception {
        byte[] csv = "product,quantity,price\nA,1e30,2\nB,10,1e308\nC,2,3\n".getBytes(StandardCharsets.UTF_8);
        JsonNode b = json(upload(ANALYSES, "huge.csv", csv, "text/csv", null));
        assertThat(b.at("/summary/validRows").asInt()).isEqualTo(1);
        assertThat(b.at("/quality/invalidRows").asInt()).isEqualTo(2);
        assertThat(b.at("/analytics/totalSales").asDouble()).isEqualTo(6.0);
    }

    @Test
    void headerOnlyFileIsAValidEmptyAnalysisWithoutNaN() throws Exception {
        ResponseEntity<String> r = upload(ANALYSES, "h.csv", "product,quantity,price\n".getBytes(StandardCharsets.UTF_8), "text/csv", null);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode b = json(r);
        assertThat(b.at("/summary/validRows").asInt()).isZero();
        assertThat(b.at("/analytics/averageSale").asDouble()).isZero();
        assertThat(b.at("/analytics/topProduct").isNull()).isTrue();
        assertThat(r.getBody()).doesNotContain("NaN", "Infinity");
    }

    @Test
    void analysisAndCleanupApplyTheSameRulesToALargerFile() throws Exception {
        byte[] csv = dataset("sales-1k.csv");
        JsonNode analysis = json(upload(ANALYSES, "k.csv", csv, "text/csv", null));
        ResponseEntity<String> cleaned = upload(CLEANUPS, "k.csv", csv, "text/csv", "text/csv");
        String[] lines = cleaned.getBody().split("\n");
        assertThat(lines.length - 1).isEqualTo(analysis.at("/summary/validRows").asInt());
        double sum = 0;
        for (int i = 1; i < lines.length; i++) {
            sum += Double.parseDouble(lines[i].split(",")[3]);
        }
        assertThat(sum).isEqualTo(analysis.at("/analytics/totalSales").asDouble(), org.assertj.core.data.Offset.offset(0.01));
        assertThat(analysis.at("/summary/originalRows").asInt())
                .isEqualTo(new String(csv, StandardCharsets.UTF_8).split("\n").length - 1);
    }

    // ---- analysis errors -------------------------------------------------------------------------

    @Test
    void emptyFileIs400() throws Exception {
        assertProblem(upload(ANALYSES, "e.csv", dataset("sales-empty.csv"), "text/csv", null), HttpStatus.BAD_REQUEST, "EMPTY_FILE");
    }

    @Test
    void wrongColumnsIs400() throws Exception {
        ResponseEntity<String> r = upload(ANALYSES, "i.csv", dataset("sales-invalid.csv"), "text/csv", null);
        assertProblem(r, HttpStatus.BAD_REQUEST, "INVALID_CSV_STRUCTURE");
        assertThat(json(r).get("detail").asText()).contains("Required columns are missing");
    }

    @Test
    void repeatedColumnsAre400() throws Exception {
        byte[] csv = "product,quantity,price,Price\nA,1,2,3\n".getBytes(StandardCharsets.UTF_8);
        ResponseEntity<String> r = upload(ANALYSES, "d.csv", csv, "text/csv", null);
        assertProblem(r, HttpStatus.BAD_REQUEST, "INVALID_CSV_STRUCTURE");
        assertThat(json(r).get("detail").asText()).isEqualTo("Columns are repeated: price");
    }

    @Test
    void rowsLongerThanTheHeaderAre400() throws Exception {
        byte[] csv = "product,quantity,price\nA,1,2,3\n".getBytes(StandardCharsets.UTF_8);
        assertProblem(upload(ANALYSES, "r.csv", csv, "text/csv", null), HttpStatus.BAD_REQUEST, "INVALID_CSV_STRUCTURE");
    }

    @Test
    void binaryAndNonUtf8ContentAre400EvenWithCsvContentType() throws Exception {
        assertProblem(upload(ANALYSES, "x.csv", new byte[] {'a', ',', 0, 1, 2}, "text/csv", null), HttpStatus.BAD_REQUEST, "INVALID_CSV_STRUCTURE");
        assertProblem(upload(ANALYSES, "x.csv", new byte[] {(byte) 0xff, (byte) 0xfe, 'a', 'b'}, "text/csv", null), HttpStatus.BAD_REQUEST, "INVALID_CSV_STRUCTURE");
    }

    @Test
    void missingFilePartIs400() throws Exception {
        awaitRuntime();
        org.springframework.util.LinkedMultiValueMap<String, Object> body = new org.springframework.util.LinkedMultiValueMap<>();
        body.add("other", "value");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        assertProblem(http.exchange(ANALYSES, HttpMethod.POST, new HttpEntity<>(body, headers), String.class),
                HttpStatus.BAD_REQUEST, "MISSING_FILE_PART");
    }

    @Test
    void filePartWithANonCsvTypeIs415() throws Exception {
        assertProblem(upload(ANALYSES, "x.csv", dataset("sales-valid.csv"), "image/png", null),
                HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_MEDIA_TYPE");
    }

    @Test
    void nonMultipartRequestIs415() throws Exception {
        awaitRuntime();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        assertProblem(http.exchange(ANALYSES, HttpMethod.POST, new HttpEntity<>("{}", headers), String.class),
                HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_MEDIA_TYPE");
    }

    @Test
    void unacceptableRepresentationIs406() throws Exception {
        assertProblem(upload(ANALYSES, "v.csv", dataset("sales-valid.csv"), "text/csv", "application/xml"),
                HttpStatus.NOT_ACCEPTABLE, "NOT_ACCEPTABLE");
    }

    @Test
    void fileOverTheLimitIs413() throws Exception {
        byte[] big = new byte[11 * 1024 * 1024];
        java.util.Arrays.fill(big, (byte) 'a');
        assertProblem(upload(ANALYSES, "big.csv", big, "text/csv", null), HttpStatus.PAYLOAD_TOO_LARGE, "FILE_TOO_LARGE");
    }

    @Test
    void unknownMethodAndUnknownPathUseProblemDetails() throws Exception {
        ResponseEntity<String> r = get(ANALYSES, null);
        assertProblem(r, HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED");
        assertThat(r.getHeaders().getAllow()).contains(HttpMethod.POST);
        assertProblem(get("/api/v1/nothing", null), HttpStatus.NOT_FOUND, "NOT_FOUND");
        assertProblem(get("/api/v2/runtime", null), HttpStatus.NOT_FOUND, "NOT_FOUND");
    }

    // ---- cleanup ---------------------------------------------------------------------------------

    @Test
    void cleanupReturnsCsvWithAServerChosenFileName() throws Exception {
        ResponseEntity<String> r = upload(CLEANUPS, "..\\..\\evil\";x.csv", dataset("sales-dirty.csv"), "text/csv", "text/csv");
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r.getHeaders().getContentType().toString()).startsWith("text/csv");
        assertThat(r.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION)).isEqualTo("attachment; filename=\"sales-cleaned.csv\"");
        assertThat(r.getBody()).isEqualTo("product,quantity,price,amount\nLaptop,2,2500,5000\nMouse,5,50,250\nUSB,3,25,75\n");
    }

    @Test
    void cleanupNeutralisesSpreadsheetFormulas() throws Exception {
        byte[] csv = "product,quantity,price\n=HYPERLINK(\"x\"),1,2.5\n".getBytes(StandardCharsets.UTF_8);
        assertThat(upload(CLEANUPS, "f.csv", csv, "text/csv", null).getBody())
                .isEqualTo("product,quantity,price,amount\n\"'=HYPERLINK(\"\"x\"\")\",1,2.5,2.5\n");
    }

    @Test
    void cleanupErrorsAreProblemJsonEvenWhenCsvWasRequested() throws Exception {
        assertProblem(upload(CLEANUPS, "e.csv", dataset("sales-empty.csv"), "text/csv", "text/csv"), HttpStatus.BAD_REQUEST, "EMPTY_FILE");
        assertProblem(upload(CLEANUPS, "v.csv", dataset("sales-valid.csv"), "text/csv", "application/json"),
                HttpStatus.NOT_ACCEPTABLE, "NOT_ACCEPTABLE");
    }

    // ---- operations ------------------------------------------------------------------------------

    @Test
    void onlyHealthIsExposedByActuator() throws Exception {
        ResponseEntity<String> health = get("/actuator/health", null);
        assertThat(health.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(health.getBody()).contains("UP").doesNotContain("graalpy");
        assertThat(get("/actuator/env", null).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}

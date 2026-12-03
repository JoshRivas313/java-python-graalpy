package com.databridge;

import com.databridge.runtime.GraalPyExecutor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.BeforeAll;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

/**
 * All HTTP tests share one Spring context, so the real GraalPy + pandas runtime
 * is initialised once (no mocks: every response comes from pandas inside GraalPy).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
abstract class AbstractApiTest {
    static final Path DATASETS = Path.of("..", "..", "06-datasets");

    @Autowired
    protected TestRestTemplate http;
    @Autowired
    protected GraalPyExecutor executor;
    @LocalServerPort
    protected int port;

    @BeforeAll
    static void noop() { }

    protected void awaitRuntime() throws Exception {
        if (executor.awaitInitialization(Duration.ofMinutes(8)) != GraalPyExecutor.State.READY) {
            throw new IllegalStateException("GraalPy runtime did not become ready");
        }
    }

    protected byte[] dataset(String name) throws Exception {
        return Files.readAllBytes(DATASETS.resolve(name));
    }

    protected ResponseEntity<String> upload(String path, String fileName, byte[] content, String partType, String accept) throws Exception {
        awaitRuntime();
        HttpHeaders partHeaders = new HttpHeaders();
        if (partType != null) {
            partHeaders.setContentType(MediaType.parseMediaType(partType));
        }
        ByteArrayResource resource = new ByteArrayResource(content) {
            @Override
            public String getFilename() {
                return fileName;
            }
        };
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new HttpEntity<>(resource, partHeaders));
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        if (accept != null) {
            headers.set(HttpHeaders.ACCEPT, accept);
        }
        return http.exchange(path, HttpMethod.POST, new HttpEntity<>(body, headers), String.class);
    }

    protected ResponseEntity<String> get(String path, String accept) throws Exception {
        awaitRuntime();
        HttpHeaders headers = new HttpHeaders();
        if (accept != null) {
            headers.set(HttpHeaders.ACCEPT, accept);
        }
        return http.exchange(path, HttpMethod.GET, new HttpEntity<>(headers), String.class);
    }
}

package com.databridge.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Python environment folder and input/runtime limits (see application.yml). */
@ConfigurationProperties(prefix = "databridge")
public record DataBridgeProperties(java.nio.file.Path pythonEnv, Csv csv, Runtime runtime) {

    public record Csv(int maxRows, int maxLineLength) {
    }

    /**
     * @param queueCapacity     requests allowed to wait for the single Python worker
     * @param queueWait         max time a request may wait in the queue before a 503
     * @param requestTimeout    max total time (wait + processing) a caller waits
     * @param retryAfterSeconds value of the Retry-After header on 503 responses
     * @param isolate           run GraalPy in a polyglot isolate (needs the "isolate" Maven profile)
     */
    public record Runtime(int queueCapacity, Duration queueWait, Duration requestTimeout, int retryAfterSeconds,
            boolean isolate) {
    }
}

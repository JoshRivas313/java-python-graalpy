package com.databridge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.databridge.runtime.GraalPyExecutor;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.springframework.test.annotation.DirtiesContext;

/**
 * Runs LAST (see junit-platform.properties) because it closes the shared runtime.
 * A second runtime cannot be started in the same JVM: GraalPy allows only one context
 * to load native modules unless python.IsolateNativeModules is enabled.
 */
@Order(Integer.MAX_VALUE)
@DirtiesContext
class GraalPyShutdownTest extends AbstractApiTest {

    @Test
    void closeReleasesTheContextAndTheWorkerThread() throws Exception {
        awaitRuntime();
        assertThat(workerThreads()).isEqualTo(1);

        executor.close();

        assertThat(executor.state()).isEqualTo(GraalPyExecutor.State.CLOSED);
        Thread.sleep(500);
        assertThat(workerThreads()).isZero();
        assertThatThrownBy(() -> executor.invoke("runtime_info", "runtime_info", v -> true))
                .isInstanceOf(IllegalStateException.class);
        executor.close(); // idempotent: Spring will call it again on shutdown
    }

    private static long workerThreads() {
        return Thread.getAllStackTraces().keySet().stream()
                .filter(t -> t.getName().equals("graalpy-worker") && t.isAlive()).count();
    }
}

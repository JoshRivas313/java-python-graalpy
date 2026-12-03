package com.databridge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.databridge.exception.RuntimeUnavailableException;
import com.databridge.runtime.GraalPyExecutor;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.graalvm.polyglot.Value;

class GraalPyExecutorTest extends AbstractApiTest {

    @Test
    void initializationIsMeasuredSeparatelyAndReady() throws Exception {
        awaitRuntime();
        assertThat(executor.state()).isEqualTo(GraalPyExecutor.State.READY);
        assertThat(executor.initializationMillis()).isPositive();
    }

    @Test
    void javaCallsAPythonFunctionAndConvertsTheResultOnTheWorker() throws Exception {
        awaitRuntime();
        String csv = Files.readString(DATASETS.resolve("sales-dirty.csv"));
        Long total = executor.invoke("csv_analyzer", "analyze",
                v -> Math.round(v.getHashValue("analytics").getHashValue("totalSales").asDouble()), csv);
        assertThat(total).isEqualTo(5325L);
    }

    @Test
    void pythonStructureErrorsSurfaceAsPythonExecutionException() throws Exception {
        awaitRuntime();
        assertThatThrownBy(() -> executor.invoke("csv_analyzer", "analyze", Value::toString, "a,b\n1,2\n"))
                .isInstanceOf(com.databridge.exception.PythonExecutionException.class)
                .satisfies(e -> assertThat(((com.databridge.exception.PythonExecutionException) e).asInvalidCsv()).isPresent());
    }

    @Test
    void concurrentCallsAreSerialisedAndNoStateLeaksBetweenRequests() throws Exception {
        awaitRuntime();
        String small = Files.readString(DATASETS.resolve("sales-dirty.csv"));
        String other = "product,quantity,price\nZ,1,10\n";
        ExecutorService clients = Executors.newFixedThreadPool(8);
        List<Future<Long>> results = new ArrayList<>();
        for (int i = 0; i < 4; i++) { // 1 running + up to 4 queued is allowed
            final String csv = i % 2 == 0 ? small : other;
            Callable<Long> call = () -> executor.invoke("csv_analyzer", "analyze",
                    v -> Math.round(v.getHashValue("analytics").getHashValue("totalSales").asDouble()), csv);
            results.add(clients.submit(call));
        }
        for (int i = 0; i < results.size(); i++) {
            assertThat(results.get(i).get()).isEqualTo(i % 2 == 0 ? 5325L : 10L);
        }
        clients.shutdownNow();
    }

    @Test
    void overloadBecomesBusyNotAnUnboundedQueue() throws Exception {
        awaitRuntime();
        String big = Files.readString(DATASETS.resolve("sales-10k.csv"));
        ExecutorService clients = Executors.newFixedThreadPool(24);
        List<Future<Boolean>> outcomes = new ArrayList<>();
        for (int i = 0; i < 24; i++) {
            outcomes.add(clients.submit(() -> {
                try {
                    executor.invoke("csv_analyzer", "analyze", v -> true, big);
                    return true;
                } catch (RuntimeUnavailableException e) {
                    assertThat(e.code()).isEqualTo("RUNTIME_BUSY");
                    return false;
                }
            }));
        }
        long ok = 0;
        long busy = 0;
        for (Future<Boolean> f : outcomes) {
            if (f.get()) ok++; else busy++;
        }
        clients.shutdownNow();
        System.out.println("overload test: ok=" + ok + " busy=" + busy);
        assertThat(ok).isPositive();
        assertThat(busy).as("with a queue of 4, 24 simultaneous heavy calls must overflow").isPositive();
    }

}

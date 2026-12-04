package com.databridge.runtime;

import com.databridge.config.DataBridgeProperties;
import com.databridge.exception.PythonExecutionException;
import com.databridge.exception.RuntimeUnavailableException;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.PolyglotException;
import org.graalvm.polyglot.Value;
import org.graalvm.python.embedding.GraalPyResources;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The only class that touches GraalPy.
 *
 * Strategy: ONE dedicated worker thread owns ONE Context. Every call is a task for that
 * thread, so Python (and pandas' native extensions) never run concurrently or on a thread
 * that did not create the Context. A bounded queue protects the service: when it is full
 * or the wait is too long the caller gets a 503, not an unbounded backlog.
 *
 * Value objects never leave this class: callers pass a converter that runs on the worker.
 */
public class GraalPyExecutor implements AutoCloseable {

    public enum State { STARTING, READY, FAILED, CLOSED }

    private static final Logger log = LoggerFactory.getLogger(GraalPyExecutor.class);
    private static final String[] MODULES = {"csv_analyzer", "csv_cleaner", "runtime_info"};

    private final DataBridgeProperties.Runtime limits;
    private final java.nio.file.Path pythonEnv;
    private final ThreadPoolExecutor worker;
    private final Future<?> initialization;
    private volatile State state = State.STARTING;
    private volatile long initMillis = -1;

    // Touched only by the worker thread.
    private Context context;
    private final Map<String, Value> modules = new HashMap<>();

    public GraalPyExecutor(DataBridgeProperties.Runtime limits, java.nio.file.Path pythonEnv) {
        this.limits = limits;
        this.pythonEnv = pythonEnv;
        this.worker = new ThreadPoolExecutor(1, 1, 0, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(limits.queueCapacity()), runnable -> {
                    Thread thread = new Thread(runnable, "graalpy-worker");
                    thread.setDaemon(true);
                    return thread;
                });
        this.initialization = worker.submit(this::initialize);
    }

    /** Runs on the worker: create the Context and import the Python modules once. */
    private void initialize() {
        long start = System.nanoTime();
        try {
            Context.Builder builder = GraalPyResources.contextBuilder(pythonEnv)
                    .option("python.WarnExperimentalFeatures", "false");
            if (limits.isolate()) {
                // Optimizing runtime on a stock JDK: Python runs as a native image inside an isolate.
                // Only Java Strings cross the boundary, so method scoping is not needed.
                builder.option("engine.SpawnIsolate", "python").option("engine.WarnMethodScoping", "false");
            }
            context = builder.build();
            for (String name : MODULES) {
                context.eval("python", "import " + name);
                modules.put(name, context.getBindings("python").getMember(name));
            }
            initMillis = (System.nanoTime() - start) / 1_000_000;
            state = State.READY;
            log.info("GraalPy runtime ready (isolate={}); initialization took {} ms (not request time)", limits.isolate(), initMillis);
        } catch (RuntimeException e) {
            state = State.FAILED;
            log.error("GraalPy runtime failed to initialize: {}", e.toString());
        }
    }

    public State state() {
        return state;
    }

    public long initializationMillis() {
        return initMillis;
    }

    /** Test/ops helper: block until initialization has finished. */
    public State awaitInitialization(Duration timeout) throws InterruptedException, TimeoutException {
        try {
            initialization.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (ExecutionException e) {
            state = State.FAILED;
        }
        return state;
    }

    /**
     * Calls module.function(args) on the worker and converts the result there.
     * Python exceptions are returned to the caller as {@link PolyglotException}
     * wrapped in {@link PythonExecutionException} unless {@code errorMapper} handles them.
     */
    public <T> T invoke(String module, String function, Function<Value, T> converter, Object... args) {
        switch (state) {
            case STARTING -> throw new RuntimeUnavailableException("RUNTIME_UNAVAILABLE",
                    "The Python runtime is still starting", limits.retryAfterSeconds());
            case FAILED, CLOSED -> throw new IllegalStateException("The Python runtime is not available");
            default -> { }
        }
        long enqueued = System.nanoTime();
        Future<T> future;
        try {
            future = worker.submit(() -> {
                long waitedMs = (System.nanoTime() - enqueued) / 1_000_000;
                if (waitedMs > limits.queueWait().toMillis()) {
                    throw new RuntimeUnavailableException("RUNTIME_BUSY",
                            "The Python runtime is busy", limits.retryAfterSeconds());
                }
                long start = System.nanoTime();
                try {
                    Value result = modules.get(module).getMember(function).execute(args);
                    return converter.apply(result);
                } finally {
                    log.debug("python {}.{} waited {} ms, ran {} ms", module, function, waitedMs,
                            (System.nanoTime() - start) / 1_000_000);
                }
            });
        } catch (RejectedExecutionException e) {
            throw new RuntimeUnavailableException("RUNTIME_BUSY", "The Python runtime is busy",
                    limits.retryAfterSeconds());
        }
        try {
            return future.get(limits.requestTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(false);
            throw new RuntimeUnavailableException("RUNTIME_BUSY",
                    "The Python runtime did not answer in time", limits.retryAfterSeconds());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PythonExecutionException("Interrupted while waiting for Python", e);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException runtime && !(cause instanceof PolyglotException)) {
                throw runtime; // our own exceptions (busy, conversion errors) pass through
            }
            if (cause instanceof PolyglotException polyglot && polyglot.isGuestException()) {
                throw new PythonExecutionException(polyglot.getMessage(), polyglot);
            }
            throw new PythonExecutionException("Unexpected failure in the Python runtime", cause);
        }
    }

    @Override
    public void close() {
        if (state == State.CLOSED) {
            return;
        }
        state = State.CLOSED;
        try {
            worker.submit(() -> {
                if (context != null) {
                    context.close();
                }
            }).get(30, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.warn("Could not close the GraalPy context cleanly: {}", e.toString());
        } finally {
            worker.shutdownNow();
        }
    }
}

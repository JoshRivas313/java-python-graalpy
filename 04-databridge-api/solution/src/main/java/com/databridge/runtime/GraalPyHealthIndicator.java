package com.databridge.runtime;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/** /actuator/health reports DOWN until the Python runtime is ready. */
@Component("graalpy")
public class GraalPyHealthIndicator implements HealthIndicator {
    private final GraalPyExecutor executor;

    public GraalPyHealthIndicator(GraalPyExecutor executor) {
        this.executor = executor;
    }

    @Override
    public Health health() {
        return executor.state() == GraalPyExecutor.State.READY
                ? Health.up().build()
                : Health.down().withDetail("state", executor.state().name()).build();
    }
}

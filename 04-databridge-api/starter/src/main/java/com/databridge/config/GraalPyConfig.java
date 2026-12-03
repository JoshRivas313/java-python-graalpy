package com.databridge.config;

import com.databridge.runtime.GraalPyExecutor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GraalPyConfig {

    /** One executor for the whole app; Spring calls close() on shutdown. */
    @Bean(destroyMethod = "close")
    public GraalPyExecutor graalPyExecutor(DataBridgeProperties properties) {
        return new GraalPyExecutor(properties.runtime(), properties.pythonEnv().toAbsolutePath());
    }
}

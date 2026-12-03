package com.databridge;

import com.databridge.config.DataBridgeProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(DataBridgeProperties.class)
public class DataBridgeApplication {
    public static void main(String[] args) {
        SpringApplication.run(DataBridgeApplication.class, args);
    }
}

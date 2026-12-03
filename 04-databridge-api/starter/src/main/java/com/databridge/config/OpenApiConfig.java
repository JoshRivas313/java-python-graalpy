package com.databridge.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI databridgeOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("DataBridge API")
                        .version("v1")
                        .description("Educational API: sales CSV analysis with pandas running inside the JVM via GraalPy. "
                                + "Local use only: no authentication."))
                .addTagsItem(new Tag().name("csv-analyses").description("Analyze a sales CSV"))
                .addTagsItem(new Tag().name("csv-cleanups").description("Clean a sales CSV"))
                .addTagsItem(new Tag().name("runtime").description("Live runtime information"));
    }
}

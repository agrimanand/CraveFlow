package com.craveflow.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI craveFlowOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Restaurant API")
                        .description("REST API for the restaurant application")
                        .version("1.0")
                        .contact(new Contact()
                                .name("CraveFlow")
                                .url("https://craveflow.dev")))
                .servers(List.of(
                        new Server().url("/api").description("Default server")
                ));
    }
}

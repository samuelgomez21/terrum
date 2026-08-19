package com.terrum.shared.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("!prod")
public class OpenApiConfig {

    @Bean
    OpenAPI terrumOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Terrum API")
                        .version("v1")
                        .description("API para la gestión inmobiliaria, comercial y operativa de Terrum."));
    }
}

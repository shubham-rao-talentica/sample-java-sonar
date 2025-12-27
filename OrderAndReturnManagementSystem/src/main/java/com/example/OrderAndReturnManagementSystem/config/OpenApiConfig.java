package com.example.OrderAndReturnManagementSystem.config;

import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.OpenAPI;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI configuration for the application. Adds application metadata displayed in the Swagger UI.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI artiCuratedOpenAPI() {
        return new OpenAPI()
                .info(new Info().title("ArtiCurated Order & Return API")
                        .description("API for managing orders, returns, invoices and refunds for ArtiCurated boutique marketplace")
                        .version("v1.0.0")
                        .contact(new Contact().name("ArtiCurated Support").email("support@articurated.example"))
                        .license(new License().name("Apache 2.0").url("http://springdoc.org")));
    }
}

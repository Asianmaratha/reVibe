package com.revibe.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.Components;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI revibeOpenApi() {
        return new OpenAPI()
                .info(new Info().title("ReVibe API").version("1.0.0")
                        .description("Smart second-hand marketplace. In dev, log in and use the returned token with "
                                + "the Authorize button (Bearer). Browsers use an HttpOnly cookie instead."))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")));
    }
}

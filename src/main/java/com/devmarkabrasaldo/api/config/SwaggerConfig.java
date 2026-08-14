package com.devmarkabrasaldo.api.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

// @Configuration tells Spring: "Hey, this class contains setup instructions! Run it when the server starts."
@Configuration
// @OpenAPIDefinition sets the global details for our Swagger page (Title, Version, Description)
@OpenAPIDefinition(
        info = @Info(title = "Fintech API", version = "v1", description = "Documentation for Fintech App backend"),
        security = @SecurityRequirement(name = "Bearer Authentication") // Applies security to all endpoints globally
)
// @SecurityScheme defines HOW we authenticate (in this case, using an HTTP Bearer token formatted as a JWT)
@SecurityScheme(
        name = "Bearer Authentication",
        type = SecuritySchemeType.HTTP,
        bearerFormat = "JWT",
        scheme = "bearer" // Creates the "Authorize" button where we can paste our token!
)
public class SwaggerConfig {
}

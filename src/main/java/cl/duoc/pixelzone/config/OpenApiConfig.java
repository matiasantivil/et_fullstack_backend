package cl.duoc.pixelzone.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Documentación Swagger disponible en /swagger-ui.html con botón "Authorize" para el JWT. */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI pixelzoneOpenApi() {
        return new OpenAPI()
                .info(new Info().title("PixelZone API").version("v1")
                        .description("API REST de la tienda online de videojuegos PixelZone (DSY1104 Desarrollo Fullstack II)."))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}

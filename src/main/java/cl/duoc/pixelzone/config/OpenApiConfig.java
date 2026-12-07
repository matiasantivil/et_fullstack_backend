package cl.duoc.pixelzone.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Documentación Swagger disponible en /swagger-ui.html con botón "Authorize" para el JWT.
 * Cada microservicio de la API se publica como un grupo propio (selector "Select a definition"
 * arriba a la derecha de Swagger UI); el grupo "00-todos" muestra la API completa.
 */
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

    // Un grupo de Swagger por microservicio.

    @Bean
    public GroupedOpenApi grupoTodos() {
        return grupo("00-todos", "/api/v1/**");
    }

    @Bean
    public GroupedOpenApi grupoAutenticacion() {
        return grupo("01-autenticacion", "/api/v1/auth/**");
    }

    @Bean
    public GroupedOpenApi grupoUsuarios() {
        return grupo("02-usuarios", "/api/v1/usuarios/**");
    }

    @Bean
    public GroupedOpenApi grupoProductos() {
        return grupo("03-productos", "/api/v1/productos/**");
    }

    @Bean
    public GroupedOpenApi grupoCategorias() {
        return grupo("04-categorias", "/api/v1/categorias/**");
    }

    @Bean
    public GroupedOpenApi grupoRegiones() {
        return grupo("05-regiones", "/api/v1/regiones/**");
    }

    @Bean
    public GroupedOpenApi grupoOrdenes() {
        return grupo("06-ordenes", "/api/v1/ordenes/**");
    }

    @Bean
    public GroupedOpenApi grupoContacto() {
        return grupo("07-contacto", "/api/v1/mensajes/**");
    }

    @Bean
    public GroupedOpenApi grupoBlog() {
        return grupo("08-blog", "/api/v1/blog/**");
    }

    @Bean
    public GroupedOpenApi grupoResenas() {
        return grupo("09-resenas", "/api/v1/resenas/**");
    }

    @Bean
    public GroupedOpenApi grupoFavoritos() {
        return grupo("10-favoritos", "/api/v1/favoritos/**");
    }

    @Bean
    public GroupedOpenApi grupoCupones() {
        return grupo("11-cupones", "/api/v1/cupones/**");
    }

    @Bean
    public GroupedOpenApi grupoCarrito() {
        return grupo("12-carrito", "/api/v1/carrito/**");
    }

    @Bean
    public GroupedOpenApi grupoPagos() {
        return grupo("13-pagos", "/api/v1/pagos/**");
    }

    @Bean
    public GroupedOpenApi grupoDespachos() {
        return grupo("14-despachos", "/api/v1/despachos/**");
    }

    @Bean
    public GroupedOpenApi grupoReportes() {
        return grupo("15-reportes", "/api/v1/reportes/**");
    }

    @Bean
    public GroupedOpenApi grupoInventario() {
        return grupo("16-inventario", "/api/v1/inventario/**");
    }

    private static GroupedOpenApi grupo(String nombre, String ruta) {
        return GroupedOpenApi.builder().group(nombre).pathsToMatch(ruta, ruta.replace("/**", "")).build();
    }
}

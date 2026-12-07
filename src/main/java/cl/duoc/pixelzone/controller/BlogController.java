package cl.duoc.pixelzone.controller;

import cl.duoc.pixelzone.model.Articulo;
import cl.duoc.pixelzone.service.BlogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/blog")
@Tag(name = "Blog", description = "Microservicio de artículos y noticias de la tienda")
public class BlogController {

    public record ArticuloRequest(
            @NotBlank(message = "El slug es obligatorio")
            @Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$", message = "El slug solo admite minúsculas, números y guiones")
            @Size(max = 100) String slug,
            @NotBlank(message = "El título es obligatorio") @Size(max = 150) String titulo,
            LocalDate fecha,
            @Size(max = 255) String imagen,
            @NotBlank(message = "El resumen es obligatorio") @Size(max = 300) String resumen,
            @Size(max = 2000) String intro,
            @Size(max = 150) String subtitulo,
            List<@Size(max = 500) String> puntos,
            @Size(max = 150) String cierreTitulo,
            @Size(max = 2000) String cierre) {

        BlogService.ArticuloDatos datos() {
            return new BlogService.ArticuloDatos(slug, titulo, fecha, imagen, resumen, intro, subtitulo, puntos,
                    cierreTitulo, cierre);
        }
    }

    private final BlogService blog;

    public BlogController(BlogService blog) {
        this.blog = blog;
    }

    @Operation(summary = "Lista los artículos del blog (público)", description = "Del más reciente al más antiguo.")
    @GetMapping
    public List<Articulo> listar() {
        return blog.listar();
    }

    @Operation(summary = "Obtiene un artículo por su slug (público)")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Artículo"),
            @ApiResponse(responseCode = "404", description = "Artículo no encontrado")})
    @GetMapping("/{slug}")
    public Articulo obtener(@PathVariable String slug) {
        return blog.obtener(slug);
    }

    @Operation(summary = "Publica un artículo (ADMINISTRADOR)")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Artículo creado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "409", description = "El slug ya existe")})
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public Articulo crear(@Valid @RequestBody ArticuloRequest req) {
        return blog.crear(req.datos());
    }

    @Operation(summary = "Edita un artículo (ADMINISTRADOR)")
    @PutMapping("/{slug}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public Articulo actualizar(@PathVariable String slug, @Valid @RequestBody ArticuloRequest req) {
        return blog.actualizar(slug, req.datos());
    }

    @Operation(summary = "Elimina un artículo (ADMINISTRADOR)")
    @DeleteMapping("/{slug}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public void eliminar(@PathVariable String slug) {
        blog.eliminar(slug);
    }
}

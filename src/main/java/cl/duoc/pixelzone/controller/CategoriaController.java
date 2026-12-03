package cl.duoc.pixelzone.controller;

import cl.duoc.pixelzone.exception.RecursoNoEncontradoException;
import cl.duoc.pixelzone.exception.ReglaNegocioException;
import cl.duoc.pixelzone.model.Categoria;
import cl.duoc.pixelzone.repository.CategoriaRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categorias")
@Tag(name = "Categorías")
public class CategoriaController {

    public record CategoriaRequest(@NotBlank(message = "El nombre es obligatorio") @Size(max = 50) String nombre) {
    }

    private final CategoriaRepository categorias;

    public CategoriaController(CategoriaRepository categorias) {
        this.categorias = categorias;
    }

    @Operation(summary = "Lista las categorías")
    @GetMapping
    public List<Categoria> listar() {
        return categorias.findAll();
    }

    @Operation(summary = "Crea una categoría (ADMINISTRADOR)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Categoria crear(@Valid @RequestBody CategoriaRequest req) {
        if (categorias.findByNombreIgnoreCase(req.nombre().trim()).isPresent()) {
            throw new ReglaNegocioException("La categoría ya existe");
        }
        return categorias.save(new Categoria(null, req.nombre().trim()));
    }

    @Operation(summary = "Elimina una categoría sin productos (ADMINISTRADOR)")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        Categoria c = categorias.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Categoría no encontrada"));
        try {
            categorias.delete(c);
            categorias.flush();
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            throw new ReglaNegocioException("No se puede eliminar una categoría que tiene productos");
        }
    }
}

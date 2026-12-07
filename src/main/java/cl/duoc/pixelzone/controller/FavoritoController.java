package cl.duoc.pixelzone.controller;

import cl.duoc.pixelzone.model.Producto;
import cl.duoc.pixelzone.service.FavoritoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/favoritos")
@Tag(name = "Favoritos", description = "Microservicio de lista de deseos del usuario autenticado")
@PreAuthorize("isAuthenticated()")
public class FavoritoController {

    private final FavoritoService favoritos;

    public FavoritoController(FavoritoService favoritos) {
        this.favoritos = favoritos;
    }

    @Operation(summary = "Mis productos favoritos")
    @GetMapping
    public List<Producto> listar(Authentication auth) {
        return favoritos.listar(auth.getName());
    }

    @Operation(summary = "Agrega un producto a favoritos", description = "Si ya estaba en la lista no se duplica.")
    @PostMapping("/{productoId}")
    @ResponseStatus(HttpStatus.CREATED)
    public Producto agregar(@PathVariable Long productoId, Authentication auth) {
        return favoritos.agregar(productoId, auth.getName());
    }

    @Operation(summary = "Quita un producto de favoritos")
    @DeleteMapping("/{productoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void quitar(@PathVariable Long productoId, Authentication auth) {
        favoritos.quitar(productoId, auth.getName());
    }
}

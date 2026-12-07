package cl.duoc.pixelzone.service;

import cl.duoc.pixelzone.exception.RecursoNoEncontradoException;
import cl.duoc.pixelzone.model.Favorito;
import cl.duoc.pixelzone.model.Producto;
import cl.duoc.pixelzone.model.Usuario;
import cl.duoc.pixelzone.repository.FavoritoRepository;
import cl.duoc.pixelzone.repository.ProductoRepository;
import cl.duoc.pixelzone.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** Microservicio de Favoritos (lista de deseos). Cada usuario administra solo su propia lista. */
@Service
public class FavoritoService {

    private final FavoritoRepository favoritos;
    private final ProductoRepository productos;
    private final UsuarioRepository usuarios;

    public FavoritoService(FavoritoRepository favoritos, ProductoRepository productos, UsuarioRepository usuarios) {
        this.favoritos = favoritos;
        this.productos = productos;
        this.usuarios = usuarios;
    }

    @Transactional(readOnly = true)
    public List<Producto> listar(String correo) {
        return favoritos.findByUsuarioCorreoIgnoreCaseOrderByFechaDesc(correo).stream().map(Favorito::getProducto).toList();
    }

    /** Agrega el producto a la lista. Si ya estaba, no lo duplica (operación idempotente). */
    @Transactional
    public Producto agregar(Long productoId, String correo) {
        Usuario u = usuario(correo);
        Producto p = productos.findById(productoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto no encontrado"));
        if (favoritos.findByUsuarioIdAndProductoId(u.getId(), productoId).isEmpty()) {
            favoritos.save(Favorito.builder().usuario(u).producto(p).fecha(LocalDateTime.now()).build());
        }
        return p;
    }

    @Transactional
    public void quitar(Long productoId, String correo) {
        Usuario u = usuario(correo);
        Favorito f = favoritos.findByUsuarioIdAndProductoId(u.getId(), productoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("El producto no está en tus favoritos"));
        favoritos.delete(f);
    }

    private Usuario usuario(String correo) {
        return usuarios.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
    }
}

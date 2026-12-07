package cl.duoc.pixelzone.service;

import cl.duoc.pixelzone.exception.RecursoNoEncontradoException;
import cl.duoc.pixelzone.exception.ReglaNegocioException;
import cl.duoc.pixelzone.model.Producto;
import cl.duoc.pixelzone.model.Resena;
import cl.duoc.pixelzone.model.Rol;
import cl.duoc.pixelzone.model.Usuario;
import cl.duoc.pixelzone.repository.OrdenRepository;
import cl.duoc.pixelzone.repository.ProductoRepository;
import cl.duoc.pixelzone.repository.ResenaRepository;
import cl.duoc.pixelzone.repository.UsuarioRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Microservicio de Reseñas.
 * Reglas: solo reseña quien compró el producto (orden no anulada), una reseña por usuario y producto,
 * calificación de 1 a 5. El autor o el ADMINISTRADOR pueden eliminarla.
 */
@Service
public class ResenaService {

    public record ResenaResponse(Long id, Long productoId, String autor, Integer calificacion, String comentario,
                                 LocalDateTime fecha) {
        static ResenaResponse de(Resena r) {
            return new ResenaResponse(r.getId(), r.getProducto().getId(), r.getUsuario().getNombre(),
                    r.getCalificacion(), r.getComentario(), r.getFecha());
        }
    }

    public record ResumenResenas(Long productoId, long cantidad, BigDecimal promedio, List<ResenaResponse> resenas) {
    }

    private final ResenaRepository resenas;
    private final ProductoRepository productos;
    private final UsuarioRepository usuarios;
    private final OrdenRepository ordenes;

    public ResenaService(ResenaRepository resenas, ProductoRepository productos, UsuarioRepository usuarios,
                         OrdenRepository ordenes) {
        this.resenas = resenas;
        this.productos = productos;
        this.usuarios = usuarios;
        this.ordenes = ordenes;
    }

    @Transactional(readOnly = true)
    public ResumenResenas delProducto(Long productoId) {
        if (!productos.existsById(productoId)) throw new RecursoNoEncontradoException("Producto no encontrado");
        List<ResenaResponse> lista = resenas.findByProductoIdOrderByFechaDesc(productoId).stream()
                .map(ResenaResponse::de).toList();
        BigDecimal promedio = lista.isEmpty() ? BigDecimal.ZERO
                : BigDecimal.valueOf(lista.stream().mapToInt(ResenaResponse::calificacion).average().orElse(0))
                .setScale(1, RoundingMode.HALF_UP);
        return new ResumenResenas(productoId, lista.size(), promedio, lista);
    }

    @Transactional
    public ResenaResponse crear(Long productoId, int calificacion, String comentario, String correo) {
        Usuario u = usuarios.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
        Producto p = productos.findById(productoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto no encontrado"));
        if (!ordenes.existsCompraVigente(u.getId(), productoId)) {
            throw new ReglaNegocioException("Solo puedes reseñar productos que hayas comprado");
        }
        if (resenas.existsByUsuarioIdAndProductoId(u.getId(), productoId)) {
            throw new ReglaNegocioException("Ya publicaste una reseña de este producto");
        }
        String texto = comentario == null || comentario.isBlank() ? null : comentario.trim();
        return ResenaResponse.de(resenas.save(Resena.builder().producto(p).usuario(u).calificacion(calificacion)
                .comentario(texto).fecha(LocalDateTime.now()).build()));
    }

    @Transactional
    public void eliminar(Long id, String correo) {
        Resena r = resenas.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Reseña no encontrada"));
        Usuario u = usuarios.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
        if (u.getRol() != Rol.ADMINISTRADOR && !r.getUsuario().getId().equals(u.getId())) {
            throw new AccessDeniedException("La reseña pertenece a otro usuario");
        }
        resenas.delete(r);
    }
}

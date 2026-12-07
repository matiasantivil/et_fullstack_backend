package cl.duoc.pixelzone.repository;

import cl.duoc.pixelzone.model.Orden;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrdenRepository extends JpaRepository<Orden, Long> {
    List<Orden> findAllByOrderByFechaDesc();
    List<Orden> findByUsuarioCorreoIgnoreCaseOrderByFechaDesc(String correo);

    boolean existsByDetallesProductoId(Long productoId);

    /** ¿El usuario compró el producto en una orden que no fue cancelada ni rechazada? (requisito para reseñar) */
    @Query("""
            select count(o) > 0 from Orden o join o.detalles d
            where o.usuario.id = :usuarioId and d.producto.id = :productoId
              and o.estado not in (cl.duoc.pixelzone.model.EstadoOrden.CANCELADA, cl.duoc.pixelzone.model.EstadoOrden.RECHAZADA)
            """)
    boolean existsCompraVigente(@Param("usuarioId") Long usuarioId, @Param("productoId") Long productoId);
}

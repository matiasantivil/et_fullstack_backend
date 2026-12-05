package cl.duoc.pixelzone.repository;

import cl.duoc.pixelzone.model.Producto;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductoRepository extends JpaRepository<Producto, Long> {
    Optional<Producto> findByCodigo(String codigo);
    boolean existsByCodigo(String codigo);
    List<Producto> findByCategoriaIdOrderByNombre(Long categoriaId);
    List<Producto> findByPrecioOfertaIsNotNullOrderByNombre();

    /** Lee el producto con bloqueo de escritura (SELECT ... FOR UPDATE) para descontar stock sin sobreventa. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.id = :id")
    Optional<Producto> lockById(@Param("id") Long id);
}

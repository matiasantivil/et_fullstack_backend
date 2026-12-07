package cl.duoc.pixelzone.repository;

import cl.duoc.pixelzone.model.Resena;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ResenaRepository extends JpaRepository<Resena, Long> {
    List<Resena> findByProductoIdOrderByFechaDesc(Long productoId);
    boolean existsByUsuarioIdAndProductoId(Long usuarioId, Long productoId);
}

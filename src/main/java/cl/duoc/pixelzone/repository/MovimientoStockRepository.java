package cl.duoc.pixelzone.repository;

import cl.duoc.pixelzone.model.MovimientoStock;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MovimientoStockRepository extends JpaRepository<MovimientoStock, Long> {
    List<MovimientoStock> findAllByOrderByFechaDescIdDesc();
    List<MovimientoStock> findByProductoIdOrderByFechaDescIdDesc(Long productoId);
}

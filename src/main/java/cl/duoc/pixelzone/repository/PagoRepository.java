package cl.duoc.pixelzone.repository;

import cl.duoc.pixelzone.model.EstadoPago;
import cl.duoc.pixelzone.model.Pago;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PagoRepository extends JpaRepository<Pago, Long> {
    List<Pago> findAllByOrderByFechaDesc();
    List<Pago> findByOrdenIdOrderByFechaDesc(Long ordenId);
    boolean existsByOrdenIdAndEstado(Long ordenId, EstadoPago estado);
}

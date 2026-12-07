package cl.duoc.pixelzone.repository;

import cl.duoc.pixelzone.model.Despacho;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DespachoRepository extends JpaRepository<Despacho, Long> {
    Optional<Despacho> findByOrdenId(Long ordenId);
}

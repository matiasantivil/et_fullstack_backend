package cl.duoc.pixelzone.repository;

import cl.duoc.pixelzone.model.Articulo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ArticuloRepository extends JpaRepository<Articulo, Long> {
    List<Articulo> findAllByOrderByFechaDesc();
    Optional<Articulo> findBySlug(String slug);
    boolean existsBySlug(String slug);
}

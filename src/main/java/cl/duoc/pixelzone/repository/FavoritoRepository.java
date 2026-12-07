package cl.duoc.pixelzone.repository;

import cl.duoc.pixelzone.model.Favorito;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FavoritoRepository extends JpaRepository<Favorito, Long> {
    List<Favorito> findByUsuarioCorreoIgnoreCaseOrderByFechaDesc(String correo);
    Optional<Favorito> findByUsuarioIdAndProductoId(Long usuarioId, Long productoId);
}

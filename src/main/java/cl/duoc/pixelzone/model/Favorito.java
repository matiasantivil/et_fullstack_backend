package cl.duoc.pixelzone.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Producto guardado en la lista de deseos de un usuario. */
@Entity
@Table(name = "favorito", uniqueConstraints = @UniqueConstraint(columnNames = {"usuario_id", "producto_id"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Favorito {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @ManyToOne(optional = false)
    @JoinColumn(name = "producto_id")
    private Producto producto;

    @Column(nullable = false)
    private LocalDateTime fecha;
}

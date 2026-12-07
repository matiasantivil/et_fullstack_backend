package cl.duoc.pixelzone.model;

import jakarta.persistence.*;
import lombok.*;

/** Línea del carrito guardado en el servidor: permite recuperar el carrito al iniciar sesión en otro equipo. */
@Entity
@Table(name = "item_carrito", uniqueConstraints = @UniqueConstraint(columnNames = {"usuario_id", "producto_id"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ItemCarrito {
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
    private Integer cantidad;
}

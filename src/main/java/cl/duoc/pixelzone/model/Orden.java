package cl.duoc.pixelzone.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orden")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Orden {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @ManyToOne(optional = false)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(nullable = false, length = 300)
    private String direccionEnvio;

    @ManyToOne
    @JoinColumn(name = "comuna_id")
    private Comuna comuna;

    // varchar (no enum nativo de MySQL) para poder agregar estados sin migrar la columna.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "varchar(20)")
    private EstadoOrden estado;

    /** Total a pagar: subtotal de productos − descuento del cupón + costo de envío. */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_entrega", length = 20, columnDefinition = "varchar(20)")
    private MetodoEntrega metodoEntrega = MetodoEntrega.DESPACHO;

    @Builder.Default
    @Column(name = "costo_envio", precision = 12, scale = 2)
    private BigDecimal costoEnvio = BigDecimal.ZERO;

    /** Descuento aplicado por cupón (0 si no se usó cupón). */
    @Builder.Default
    @Column(precision = 12, scale = 2)
    private BigDecimal descuento = BigDecimal.ZERO;

    /** Código del cupón usado en la compra, si hubo uno. */
    @Column(name = "codigo_cupon", length = 30)
    private String codigoCupon;

    @Builder.Default
    @OneToMany(mappedBy = "orden", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetalleOrden> detalles = new ArrayList<>();
}

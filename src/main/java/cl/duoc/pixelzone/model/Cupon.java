package cl.duoc.pixelzone.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Cupón de descuento porcentual con fecha de vencimiento y monto mínimo de compra. */
@Entity
@Table(name = "cupon")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Cupon {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Código en mayúsculas que escribe el cliente (ej. DUOC10). */
    @Column(nullable = false, unique = true, length = 30)
    private String codigo;

    /** Porcentaje de descuento entre 1 y 90. */
    @Column(nullable = false)
    private Integer porcentaje;

    /** Monto mínimo de productos para usar el cupón (0 = sin mínimo). */
    @Builder.Default
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal montoMinimo = BigDecimal.ZERO;

    private LocalDate vence;

    @Builder.Default
    @Column(nullable = false)
    private Boolean activo = true;

    public boolean estaVigente(LocalDate hoy) {
        return Boolean.TRUE.equals(activo) && (vence == null || !hoy.isAfter(vence));
    }
}

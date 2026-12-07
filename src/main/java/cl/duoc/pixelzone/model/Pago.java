package cl.duoc.pixelzone.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Transacción de pago asociada a una orden (pasarela de pago simulada). */
@Entity
@Table(name = "pago")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Pago {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "orden_id")
    private Orden orden;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal monto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "varchar(20)")
    private MedioPago medio;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "varchar(20)")
    private EstadoPago estado;

    /** Código entregado por la pasarela cuando el pago se aprueba. */
    @Column(length = 20)
    private String codigoAutorizacion;

    /** Últimos 4 dígitos de la tarjeta (nunca se guarda el número completo). */
    @Column(length = 4)
    private String ultimosDigitos;

    @Column(nullable = false)
    private LocalDateTime fecha;
}

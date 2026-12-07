package cl.duoc.pixelzone.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Datos de envío de una orden: empresa de transporte, código de seguimiento y fechas. */
@Entity
@Table(name = "despacho")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Despacho {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "orden_id", unique = true)
    private Orden orden;

    @Column(nullable = false, length = 50)
    private String empresa;

    @Column(nullable = false, length = 50)
    private String codigoSeguimiento;

    private LocalDate fechaEstimada;

    @Column(nullable = false)
    private LocalDateTime actualizado;
}

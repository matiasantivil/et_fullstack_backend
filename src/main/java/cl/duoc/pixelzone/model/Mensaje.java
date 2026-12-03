package cl.duoc.pixelzone.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Mensaje enviado desde el formulario de contacto de la tienda. */
@Entity
@Table(name = "mensaje")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Mensaje {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(length = 100)
    private String correo;

    @Column(nullable = false, length = 500)
    private String comentario;

    @Column(nullable = false)
    private LocalDateTime fecha;
}

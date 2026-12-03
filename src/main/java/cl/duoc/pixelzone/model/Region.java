package cl.duoc.pixelzone.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "region")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Region {
    @Id
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;
}

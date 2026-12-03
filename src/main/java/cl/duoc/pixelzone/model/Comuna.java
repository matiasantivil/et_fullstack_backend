package cl.duoc.pixelzone.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "comuna")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Comuna {
    @Id
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @JsonIgnore
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "region_id")
    private Region region;
}

package cl.duoc.pixelzone.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Artículo del blog de la tienda (noticias y recomendaciones). */
@Entity
@Table(name = "articulo")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Articulo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identificador legible usado en la URL del blog (ej. regreso-retro-gaming). */
    @Column(nullable = false, unique = true, length = 100)
    private String slug;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(length = 255)
    private String imagen;

    @Column(nullable = false, length = 300)
    private String resumen;

    @Column(length = 2000)
    private String intro;

    @Column(length = 150)
    private String subtitulo;

    @Builder.Default
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "articulo_punto", joinColumns = @JoinColumn(name = "articulo_id"))
    @OrderColumn(name = "posicion")
    @Column(name = "texto", length = 500)
    private List<String> puntos = new ArrayList<>();

    @Column(length = 150)
    private String cierreTitulo;

    @Column(length = 2000)
    private String cierre;
}

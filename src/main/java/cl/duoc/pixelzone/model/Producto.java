package cl.duoc.pixelzone.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "producto")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Producto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String codigo;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(length = 500)
    private String descripcion;

    /** Precio en CLP; 0 significa producto gratuito. */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal precio;

    /** Precio rebajado opcional: si existe, el producto aparece en Ofertas. */
    @Column(precision = 12, scale = 2)
    private BigDecimal precioOferta;

    @Column(nullable = false)
    private Integer stock;

    private Integer stockCritico;

    @Column(length = 255)
    private String imagen;

    @ManyToOne(optional = false)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    public boolean isAlertaStock() {
        return stockCritico != null && stock <= stockCritico;
    }

    public BigDecimal getPrecioFinal() {
        return precioOferta != null ? precioOferta : precio;
    }
}

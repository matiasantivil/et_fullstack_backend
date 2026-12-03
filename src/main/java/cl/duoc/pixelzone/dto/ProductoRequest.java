package cl.duoc.pixelzone.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record ProductoRequest(
        @NotBlank(message = "El código es obligatorio")
        @Size(min = 3, max = 50, message = "El código debe tener al menos 3 caracteres")
        String codigo,

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar 100 caracteres")
        String nombre,

        @Size(max = 500, message = "La descripción no puede superar 500 caracteres")
        String descripcion,

        @NotNull(message = "El precio es obligatorio")
        @DecimalMin(value = "0", message = "El precio no puede ser negativo")
        BigDecimal precio,

        @DecimalMin(value = "0", message = "El precio de oferta no puede ser negativo")
        BigDecimal precioOferta,

        @NotNull(message = "El stock es obligatorio")
        @Min(value = 0, message = "El stock debe ser 0 o mayor")
        Integer stock,

        @Min(value = 0, message = "El stock crítico debe ser 0 o mayor")
        Integer stockCritico,

        @NotNull(message = "La categoría es obligatoria")
        Long categoriaId,

        @Size(max = 255, message = "La ruta de la imagen no puede superar 255 caracteres")
        String imagen) {
}

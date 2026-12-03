package cl.duoc.pixelzone.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

public record OrdenRequest(
        @NotEmpty(message = "La orden debe tener al menos un producto")
        List<@Valid Item> items,

        @NotBlank(message = "La dirección de envío es obligatoria")
        @Size(max = 300, message = "La dirección no puede superar 300 caracteres")
        String direccionEnvio,

        @NotNull(message = "La comuna es obligatoria")
        Long comunaId) {

    public record Item(
            @NotNull(message = "El producto es obligatorio") Long productoId,
            @NotNull @Min(value = 1, message = "La cantidad mínima es 1")
            @Max(value = 10, message = "La cantidad máxima por producto es 10") Integer cantidad) {
    }
}

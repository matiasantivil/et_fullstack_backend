package cl.duoc.pixelzone.dto;

import cl.duoc.pixelzone.model.MetodoEntrega;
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
        Long comunaId,

        /** Opcional: si no se envía se asume DESPACHO. */
        MetodoEntrega metodoEntrega,

        /** Opcional: código de un cupón de descuento (microservicio de Cupones). */
        @Size(max = 30, message = "El código del cupón no puede superar 30 caracteres")
        String codigoCupon) {

    /** Constructor sin método de entrega (compatibilidad): se asume despacho a domicilio. */
    public OrdenRequest(List<Item> items, String direccionEnvio, Long comunaId) {
        this(items, direccionEnvio, comunaId, null, null);
    }

    /** Constructor sin cupón. */
    public OrdenRequest(List<Item> items, String direccionEnvio, Long comunaId, MetodoEntrega metodoEntrega) {
        this(items, direccionEnvio, comunaId, metodoEntrega, null);
    }

    public boolean tieneCupon() {
        return codigoCupon != null && !codigoCupon.isBlank();
    }

    public MetodoEntrega metodoEntregaODefecto() {
        return metodoEntrega == null ? MetodoEntrega.DESPACHO : metodoEntrega;
    }

    public record Item(
            @NotNull(message = "El producto es obligatorio") Long productoId,
            @NotNull @Min(value = 1, message = "La cantidad mínima es 1")
            @Max(value = 10, message = "La cantidad máxima por producto es 10") Integer cantidad) {
    }
}

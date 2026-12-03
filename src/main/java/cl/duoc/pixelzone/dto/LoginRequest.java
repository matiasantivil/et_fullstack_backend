package cl.duoc.pixelzone.dto;

import cl.duoc.pixelzone.validation.Patrones;
import jakarta.validation.constraints.*;

public record LoginRequest(
        @NotBlank(message = "El correo es obligatorio")
        @Size(max = 100, message = "El correo no puede superar 100 caracteres")
        @Pattern(regexp = Patrones.CORREO_PERMITIDO, flags = Pattern.Flag.CASE_INSENSITIVE, message = Patrones.MENSAJE_CORREO)
        String correo,

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 4, max = 10, message = "La contraseña debe tener entre 4 y 10 caracteres")
        String password) {
}

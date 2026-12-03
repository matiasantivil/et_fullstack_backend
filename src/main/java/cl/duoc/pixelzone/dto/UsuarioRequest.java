package cl.duoc.pixelzone.dto;

import cl.duoc.pixelzone.model.Rol;
import cl.duoc.pixelzone.validation.Patrones;
import cl.duoc.pixelzone.validation.RunValido;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

/**
 * Datos de un usuario. Se usa para el registro (el rol se ignora y queda CLIENTE)
 * y para el mantenedor del administrador (el rol es obligatorio).
 */
public record UsuarioRequest(
        @NotBlank(message = "El RUN es obligatorio")
        @Size(min = 7, max = 9, message = "El RUN debe tener entre 7 y 9 caracteres")
        @RunValido
        String run,

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 50, message = "El nombre no puede superar 50 caracteres")
        String nombre,

        @NotBlank(message = "Los apellidos son obligatorios")
        @Size(max = 100, message = "Los apellidos no pueden superar 100 caracteres")
        String apellidos,

        @NotBlank(message = "El correo es obligatorio")
        @Size(max = 100, message = "El correo no puede superar 100 caracteres")
        @Pattern(regexp = Patrones.CORREO_PERMITIDO, flags = Pattern.Flag.CASE_INSENSITIVE, message = Patrones.MENSAJE_CORREO)
        String correo,

        @Size(min = 4, max = 10, message = "La contraseña debe tener entre 4 y 10 caracteres")
        String password,

        @Past(message = "La fecha de nacimiento debe estar en el pasado")
        LocalDate fechaNacimiento,

        Rol rol,

        @NotNull(message = "La comuna es obligatoria")
        Long comunaId,

        @NotBlank(message = "La dirección es obligatoria")
        @Size(max = 300, message = "La dirección no puede superar 300 caracteres")
        String direccion) {
}

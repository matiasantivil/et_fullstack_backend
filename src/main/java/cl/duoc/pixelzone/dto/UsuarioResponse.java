package cl.duoc.pixelzone.dto;

import cl.duoc.pixelzone.model.Rol;
import cl.duoc.pixelzone.model.Usuario;

import java.time.LocalDate;

public record UsuarioResponse(Long id, String run, String nombre, String apellidos, String correo,
                              LocalDate fechaNacimiento, Rol rol, Long regionId, Long comunaId,
                              String comuna, String direccion) {

    public static UsuarioResponse de(Usuario u) {
        var c = u.getComuna();
        return new UsuarioResponse(u.getId(), u.getRun(), u.getNombre(), u.getApellidos(), u.getCorreo(),
                u.getFechaNacimiento(), u.getRol(),
                c != null ? c.getRegion().getId() : null, c != null ? c.getId() : null,
                c != null ? c.getNombre() : null, u.getDireccion());
    }
}

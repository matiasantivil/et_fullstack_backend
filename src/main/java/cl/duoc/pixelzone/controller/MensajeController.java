package cl.duoc.pixelzone.controller;

import cl.duoc.pixelzone.model.Mensaje;
import cl.duoc.pixelzone.repository.MensajeRepository;
import cl.duoc.pixelzone.validation.Patrones;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/mensajes")
@Tag(name = "Contacto", description = "Mensajes enviados desde el formulario de contacto")
public class MensajeController {

    public record MensajeRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 100, message = "El nombre no puede superar 100 caracteres")
            String nombre,
            @Size(max = 100, message = "El correo no puede superar 100 caracteres")
            @Pattern(regexp = "^$|" + Patrones.CORREO_PERMITIDO, flags = Pattern.Flag.CASE_INSENSITIVE, message = Patrones.MENSAJE_CORREO)
            String correo,
            @NotBlank(message = "El comentario es obligatorio")
            @Size(max = 500, message = "El comentario no puede superar 500 caracteres")
            String comentario) {
    }

    private final MensajeRepository mensajes;

    public MensajeController(MensajeRepository mensajes) {
        this.mensajes = mensajes;
    }

    @Operation(summary = "Envía un mensaje de contacto (público)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mensaje enviar(@Valid @RequestBody MensajeRequest req) {
        String correo = req.correo() == null || req.correo().isBlank() ? null : req.correo().trim().toLowerCase();
        return mensajes.save(Mensaje.builder().nombre(req.nombre().trim()).correo(correo)
                .comentario(req.comentario().trim()).fecha(LocalDateTime.now()).build());
    }

    @Operation(summary = "Lista los mensajes recibidos (ADMINISTRADOR)")
    @GetMapping
    public List<Mensaje> listar() {
        return mensajes.findAllByOrderByFechaDesc();
    }
}

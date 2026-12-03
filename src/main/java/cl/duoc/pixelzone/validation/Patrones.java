package cl.duoc.pixelzone.validation;

public final class Patrones {
    /** Solo correos @duoc.cl, @profesor.duoc.cl y @gmail.com. */
    public static final String CORREO_PERMITIDO = "^[^\\s@]+@(duoc\\.cl|profesor\\.duoc\\.cl|gmail\\.com)$";
    public static final String MENSAJE_CORREO = "Solo se aceptan correos @duoc.cl, @profesor.duoc.cl o @gmail.com";

    private Patrones() {
    }
}

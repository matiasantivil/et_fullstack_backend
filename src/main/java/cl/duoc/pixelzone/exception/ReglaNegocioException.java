package cl.duoc.pixelzone.exception;

/** Se lanza cuando una operación no cumple una regla de negocio (stock, duplicados, etc.). */
public class ReglaNegocioException extends RuntimeException {
    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}

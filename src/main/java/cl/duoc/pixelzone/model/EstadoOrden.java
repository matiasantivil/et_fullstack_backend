package cl.duoc.pixelzone.model;

/**
 * Ciclo de vida de una orden.
 * PAGADA → ENVIADA → ENTREGADA es el camino normal.
 * CANCELADA (por el cliente) y RECHAZADA (por el administrador) anulan la orden y devuelven el stock.
 */
public enum EstadoOrden {
    PAGADA, ENVIADA, ENTREGADA, CANCELADA, RECHAZADA;

    /** ¿La orden quedó anulada? En ese caso su stock ya fue devuelto. */
    public boolean esAnulada() {
        return this == CANCELADA || this == RECHAZADA;
    }
}

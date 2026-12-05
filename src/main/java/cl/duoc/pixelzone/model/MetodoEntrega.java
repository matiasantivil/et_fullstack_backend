package cl.duoc.pixelzone.model;

/** Opciones de entrega que el cliente elige en el checkout. */
public enum MetodoEntrega {
    /** Despacho a domicilio: tiene costo, salvo compras sobre el monto de envío gratis. */
    DESPACHO,
    /** Retiro en tienda: siempre gratis. */
    RETIRO_TIENDA
}

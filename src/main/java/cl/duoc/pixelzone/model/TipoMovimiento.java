package cl.duoc.pixelzone.model;

/** Tipos de movimiento de inventario. */
public enum TipoMovimiento {
    /** Llegada de unidades (compra a proveedor). Suma stock. */
    ENTRADA,
    /** Merma, pérdida o devolución a proveedor. Resta stock. */
    SALIDA,
    /** Conteo físico: fija el stock al valor indicado. */
    AJUSTE
}

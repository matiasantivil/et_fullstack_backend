package cl.duoc.pixelzone.service;

import cl.duoc.pixelzone.exception.RecursoNoEncontradoException;
import cl.duoc.pixelzone.exception.ReglaNegocioException;
import cl.duoc.pixelzone.model.MovimientoStock;
import cl.duoc.pixelzone.model.Producto;
import cl.duoc.pixelzone.model.TipoMovimiento;
import cl.duoc.pixelzone.repository.MovimientoStockRepository;
import cl.duoc.pixelzone.repository.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Microservicio de Inventario: registra entradas, salidas y ajustes de stock con su historial (kardex).
 * El producto se lee con bloqueo de escritura para no chocar con una compra simultánea.
 */
@Service
public class InventarioService {

    private final MovimientoStockRepository movimientos;
    private final ProductoRepository productos;

    public InventarioService(MovimientoStockRepository movimientos, ProductoRepository productos) {
        this.movimientos = movimientos;
        this.productos = productos;
    }

    @Transactional(readOnly = true)
    public List<MovimientoStock> listar(Long productoId) {
        return productoId == null ? movimientos.findAllByOrderByFechaDescIdDesc()
                : movimientos.findByProductoIdOrderByFechaDescIdDesc(productoId);
    }

    @Transactional
    public MovimientoStock registrar(Long productoId, TipoMovimiento tipo, int cantidad, String motivo, String responsable) {
        Producto p = productos.lockById(productoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto no encontrado"));
        int anterior = p.getStock();
        int nuevo = switch (tipo) {
            case ENTRADA -> {
                if (cantidad < 1) throw new ReglaNegocioException("Una entrada debe ser de al menos 1 unidad");
                yield anterior + cantidad;
            }
            case SALIDA -> {
                if (cantidad < 1) throw new ReglaNegocioException("Una salida debe ser de al menos 1 unidad");
                if (cantidad > anterior) throw new ReglaNegocioException("No hay stock suficiente para la salida (disponible: " + anterior + ")");
                yield anterior - cantidad;
            }
            case AJUSTE -> {
                if (cantidad < 0) throw new ReglaNegocioException("El stock ajustado no puede ser negativo");
                yield cantidad;
            }
        };
        p.setStock(nuevo);
        productos.save(p);
        return movimientos.save(MovimientoStock.builder().producto(p).tipo(tipo).cantidad(cantidad)
                .stockAnterior(anterior).stockNuevo(nuevo).motivo(motivo.trim()).responsable(responsable)
                .fecha(LocalDateTime.now()).build());
    }
}

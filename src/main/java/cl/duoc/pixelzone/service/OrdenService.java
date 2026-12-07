package cl.duoc.pixelzone.service;

import cl.duoc.pixelzone.dto.OrdenRequest;
import cl.duoc.pixelzone.dto.OrdenResponse;
import cl.duoc.pixelzone.exception.RecursoNoEncontradoException;
import cl.duoc.pixelzone.exception.ReglaNegocioException;
import cl.duoc.pixelzone.model.Comuna;
import cl.duoc.pixelzone.model.DetalleOrden;
import cl.duoc.pixelzone.model.EstadoOrden;
import cl.duoc.pixelzone.model.MetodoEntrega;
import cl.duoc.pixelzone.model.Orden;
import cl.duoc.pixelzone.model.Producto;
import cl.duoc.pixelzone.model.Usuario;
import cl.duoc.pixelzone.repository.ComunaRepository;
import cl.duoc.pixelzone.repository.OrdenRepository;
import cl.duoc.pixelzone.repository.ProductoRepository;
import cl.duoc.pixelzone.repository.UsuarioRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lógica de negocio de las órdenes (checkout) y su consulta.
 *
 * Reglas de la compra:
 * <ul>
 *   <li>cada producto debe existir y tener stock suficiente;</li>
 *   <li>máximo 10 unidades por producto (validado en {@link OrdenRequest}) y 1 unidad si el producto es gratuito;</li>
 *   <li>no se repite un producto en la misma orden;</li>
 *   <li>el precio se toma del servidor (precio de oferta si existe), nunca del cliente;</li>
 *   <li>el stock se descuenta en la misma transacción: si un producto falla, no se guarda nada;</li>
 *   <li>despacho a domicilio cuesta {@value #COSTO_DESPACHO} CLP, gratis desde {@value #ENVIO_GRATIS_DESDE} CLP; retiro en tienda es gratis;</li>
 *   <li>un cupón válido (microservicio de Cupones) descuenta su porcentaje del subtotal; el envío se calcula sobre el subtotal sin descuento;</li>
 *   <li>el cliente puede cancelar su orden solo mientras está PAGADA (aún no enviada).</li>
 * </ul>
 */
@Service
public class OrdenService {

    public static final int COSTO_DESPACHO = 3990;
    public static final int ENVIO_GRATIS_DESDE = 50000;

    private final OrdenRepository ordenRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ComunaRepository comunaRepository;
    private final CuponService cuponService;

    public OrdenService(OrdenRepository ordenRepository,
                        ProductoRepository productoRepository,
                        UsuarioRepository usuarioRepository,
                        ComunaRepository comunaRepository,
                        CuponService cuponService) {
        this.cuponService = cuponService;
        this.ordenRepository = ordenRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
        this.comunaRepository = comunaRepository;
    }

    /**
     * Crea una orden pagada a nombre del usuario autenticado y descuenta el stock.
     * Todo ocurre en una sola transacción: si una línea falla, no se guarda nada.
     */
    @Transactional
    public OrdenResponse crear(OrdenRequest request, String correoCliente) {
        Usuario cliente = buscarUsuario(correoCliente);
        Comuna comuna = buscarComuna(request.comunaId());
        validarProductosNoRepetidos(request.items());

        MetodoEntrega metodoEntrega = request.metodoEntregaODefecto();
        Orden orden = nuevaOrden(cliente, comuna, request.direccionEnvio(), metodoEntrega);
        BigDecimal total = BigDecimal.ZERO;

        for (OrdenRequest.Item item : ordenadosPorProducto(request.items())) {
            Producto producto = bloquearProducto(item.productoId());
            validarCantidad(producto, item.cantidad());
            descontarStock(producto, item.cantidad());
            orden.getDetalles().add(nuevoDetalle(orden, producto, item.cantidad()));
            total = total.add(subtotal(producto, item.cantidad()));
        }

        BigDecimal envio = costoEnvio(metodoEntrega, total);
        BigDecimal descuento = BigDecimal.ZERO;
        if (request.tieneCupon()) {
            var cupon = cuponService.validar(request.codigoCupon(), total);
            descuento = cupon.descuento();
            orden.setCodigoCupon(cupon.codigo());
        }
        orden.setDescuento(descuento);
        orden.setCostoEnvio(envio);
        orden.setTotal(total.subtract(descuento).add(envio));
        return OrdenResponse.de(ordenRepository.save(orden));
    }

    /** Todas las órdenes, de la más reciente a la más antigua (ADMINISTRADOR y VENDEDOR). */
    @Transactional(readOnly = true)
    public List<OrdenResponse> listar() {
        return ordenRepository.findAllByOrderByFechaDesc().stream()
                .map(OrdenResponse::de)
                .toList();
    }

    /** Órdenes de un cliente: cada usuario solo ve las suyas. */
    @Transactional(readOnly = true)
    public List<OrdenResponse> delCliente(String correo) {
        return ordenRepository.findByUsuarioCorreoIgnoreCaseOrderByFechaDesc(correo).stream()
                .map(OrdenResponse::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrdenResponse obtener(Long id) {
        return OrdenResponse.de(buscarOrden(id));
    }

    /**
     * Cambia el estado de una orden (ADMINISTRADOR).
     * Al anularla (RECHAZADA o CANCELADA) se devuelve el stock una sola vez;
     * una orden anulada no puede volver a un estado activo porque su stock ya fue liberado.
     */
    @Transactional
    public OrdenResponse cambiarEstado(Long id, EstadoOrden nuevoEstado) {
        Orden orden = buscarOrden(id);
        EstadoOrden actual = orden.getEstado();
        if (actual.esAnulada() && !nuevoEstado.esAnulada()) {
            throw new ReglaNegocioException("La orden está " + actual + " y no puede reactivarse");
        }
        if (nuevoEstado.esAnulada() && !actual.esAnulada()) {
            devolverStock(orden);
        }
        orden.setEstado(nuevoEstado);
        return OrdenResponse.de(orden);
    }

    /** El cliente cancela su propia orden mientras aún no ha sido enviada; el stock vuelve al inventario. */
    @Transactional
    public OrdenResponse cancelarPorCliente(Long id, String correoCliente) {
        Orden orden = buscarOrden(id);
        if (!orden.getUsuario().getCorreo().equalsIgnoreCase(correoCliente)) {
            throw new AccessDeniedException("La orden pertenece a otro usuario");
        }
        if (orden.getEstado() != EstadoOrden.PAGADA) {
            throw new ReglaNegocioException("Solo se pueden cancelar órdenes que aún no han sido enviadas");
        }
        devolverStock(orden);
        orden.setEstado(EstadoOrden.CANCELADA);
        return OrdenResponse.de(orden);
    }

    /** Costo de envío según el método elegido y el subtotal de productos. */
    public static BigDecimal costoEnvio(MetodoEntrega metodo, BigDecimal subtotal) {
        boolean esGratis = metodo == MetodoEntrega.RETIRO_TIENDA
                || subtotal.compareTo(BigDecimal.valueOf(ENVIO_GRATIS_DESDE)) >= 0;
        return esGratis ? BigDecimal.ZERO : BigDecimal.valueOf(COSTO_DESPACHO);
    }

    // ---------- Métodos auxiliares ----------

    private Usuario buscarUsuario(String correo) {
        return usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
    }

    private Comuna buscarComuna(Long comunaId) {
        return comunaRepository.findById(comunaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("La comuna no existe"));
    }

    private Orden buscarOrden(Long id) {
        return ordenRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Orden no encontrada"));
    }

    private void validarProductosNoRepetidos(List<OrdenRequest.Item> items) {
        Set<Long> vistos = new HashSet<>();
        for (OrdenRequest.Item item : items) {
            if (!vistos.add(item.productoId())) {
                throw new ReglaNegocioException("Un producto aparece repetido en la orden");
            }
        }
    }

    /** Orden estable por id de producto: evita bloqueos cruzados entre compras simultáneas. */
    private List<OrdenRequest.Item> ordenadosPorProducto(List<OrdenRequest.Item> items) {
        return items.stream()
                .sorted(Comparator.comparing(OrdenRequest.Item::productoId))
                .toList();
    }

    /** Busca el producto y lo bloquea hasta terminar la transacción, para que dos compras no vendan el mismo stock. */
    private Producto bloquearProducto(Long productoId) {
        return productoRepository.lockById(productoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto " + productoId + " no encontrado"));
    }

    private void validarCantidad(Producto producto, int cantidad) {
        boolean esGratuito = producto.getPrecioFinal().signum() == 0;
        if (esGratuito && cantidad > 1) {
            throw new ReglaNegocioException(producto.getNombre() + " es gratuito y se limita a 1 unidad");
        }
        if (cantidad > producto.getStock()) {
            throw new ReglaNegocioException("No hay stock suficiente de " + producto.getNombre()
                    + " (disponible: " + producto.getStock() + ")");
        }
    }

    private void descontarStock(Producto producto, int cantidad) {
        producto.setStock(producto.getStock() - cantidad);
    }

    private void devolverStock(Orden orden) {
        for (DetalleOrden detalle : orden.getDetalles()) {
            Producto producto = detalle.getProducto();
            producto.setStock(producto.getStock() + detalle.getCantidad());
        }
    }

    private Orden nuevaOrden(Usuario cliente, Comuna comuna, String direccionEnvio, MetodoEntrega metodoEntrega) {
        return Orden.builder()
                .metodoEntrega(metodoEntrega)
                .fecha(LocalDateTime.now())
                .usuario(cliente)
                .direccionEnvio(direccionEnvio.trim())
                .comuna(comuna)
                .estado(EstadoOrden.PAGADA)
                .total(BigDecimal.ZERO)
                .build();
    }

    /** El precio unitario se congela en el detalle: si el producto cambia de precio, la orden no cambia. */
    private DetalleOrden nuevoDetalle(Orden orden, Producto producto, int cantidad) {
        return DetalleOrden.builder()
                .orden(orden)
                .producto(producto)
                .cantidad(cantidad)
                .precioUnitario(producto.getPrecioFinal())
                .build();
    }

    private BigDecimal subtotal(Producto producto, int cantidad) {
        return producto.getPrecioFinal().multiply(BigDecimal.valueOf(cantidad));
    }
}

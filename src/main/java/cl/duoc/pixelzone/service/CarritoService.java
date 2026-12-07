package cl.duoc.pixelzone.service;

import cl.duoc.pixelzone.exception.RecursoNoEncontradoException;
import cl.duoc.pixelzone.exception.ReglaNegocioException;
import cl.duoc.pixelzone.model.ItemCarrito;
import cl.duoc.pixelzone.model.MetodoEntrega;
import cl.duoc.pixelzone.model.Producto;
import cl.duoc.pixelzone.model.Usuario;
import cl.duoc.pixelzone.repository.ItemCarritoRepository;
import cl.duoc.pixelzone.repository.ProductoRepository;
import cl.duoc.pixelzone.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Microservicio de Carrito: guarda el carrito del usuario en el servidor.
 * Aplica las mismas reglas que el checkout: máximo 10 unidades por producto, 1 si es gratuito
 * y nunca más que el stock disponible. Los precios siempre se calculan en el servidor.
 */
@Service
public class CarritoService {

    public static final int MAXIMO_POR_PRODUCTO = 10;

    public record Linea(Long productoId, String codigo, String nombre, String imagen, BigDecimal precioUnitario,
                        Integer cantidad, BigDecimal subtotal, Integer stockDisponible) {
    }

    public record CarritoResponse(List<Linea> items, int unidades, BigDecimal subtotal,
                                  BigDecimal costoDespacho, BigDecimal totalConDespacho) {
    }

    private final ItemCarritoRepository items;
    private final ProductoRepository productos;
    private final UsuarioRepository usuarios;

    public CarritoService(ItemCarritoRepository items, ProductoRepository productos, UsuarioRepository usuarios) {
        this.items = items;
        this.productos = productos;
        this.usuarios = usuarios;
    }

    @Transactional(readOnly = true)
    public CarritoResponse ver(String correo) {
        return armar(usuario(correo));
    }

    /** Fija la cantidad de un producto en el carrito (lo agrega si no estaba). */
    @Transactional
    public CarritoResponse fijarCantidad(Long productoId, int cantidad, String correo) {
        Usuario u = usuario(correo);
        Producto p = productos.findById(productoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto no encontrado"));
        validarCantidad(p, cantidad);
        ItemCarrito item = items.findByUsuarioIdAndProductoId(u.getId(), productoId)
                .orElseGet(() -> ItemCarrito.builder().usuario(u).producto(p).build());
        item.setCantidad(cantidad);
        items.save(item);
        return armar(u);
    }

    @Transactional
    public CarritoResponse quitar(Long productoId, String correo) {
        Usuario u = usuario(correo);
        ItemCarrito item = items.findByUsuarioIdAndProductoId(u.getId(), productoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("El producto no está en el carrito"));
        items.delete(item);
        items.flush();
        return armar(u);
    }

    @Transactional
    public void vaciar(String correo) {
        items.deleteByUsuarioId(usuario(correo).getId());
    }

    private void validarCantidad(Producto p, int cantidad) {
        if (cantidad < 1 || cantidad > MAXIMO_POR_PRODUCTO) {
            throw new ReglaNegocioException("La cantidad debe estar entre 1 y " + MAXIMO_POR_PRODUCTO);
        }
        if (p.getPrecioFinal().signum() == 0 && cantidad > 1) {
            throw new ReglaNegocioException("Los juegos gratuitos se agregan de a 1 unidad");
        }
        if (cantidad > p.getStock()) {
            throw new ReglaNegocioException("Stock insuficiente para " + p.getNombre() + " (disponible: " + p.getStock() + ")");
        }
    }

    private CarritoResponse armar(Usuario u) {
        List<Linea> lineas = items.findByUsuarioIdOrderById(u.getId()).stream().map(i -> {
            Producto p = i.getProducto();
            BigDecimal precio = p.getPrecioFinal();
            return new Linea(p.getId(), p.getCodigo(), p.getNombre(), p.getImagen(), precio, i.getCantidad(),
                    precio.multiply(BigDecimal.valueOf(i.getCantidad())), p.getStock());
        }).toList();
        BigDecimal subtotal = lineas.stream().map(Linea::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        int unidades = lineas.stream().mapToInt(Linea::cantidad).sum();
        BigDecimal envio = lineas.isEmpty() ? BigDecimal.ZERO : OrdenService.costoEnvio(MetodoEntrega.DESPACHO, subtotal);
        return new CarritoResponse(lineas, unidades, subtotal, envio, subtotal.add(envio));
    }

    private Usuario usuario(String correo) {
        return usuarios.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
    }
}

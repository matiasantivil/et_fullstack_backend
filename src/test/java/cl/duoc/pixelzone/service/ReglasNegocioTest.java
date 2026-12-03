package cl.duoc.pixelzone.service;

import cl.duoc.pixelzone.dto.OrdenRequest;
import cl.duoc.pixelzone.dto.OrdenResponse;
import cl.duoc.pixelzone.dto.ProductoRequest;
import cl.duoc.pixelzone.exception.RecursoNoEncontradoException;
import cl.duoc.pixelzone.exception.ReglaNegocioException;
import cl.duoc.pixelzone.model.EstadoOrden;
import cl.duoc.pixelzone.model.Producto;
import cl.duoc.pixelzone.repository.ComunaRepository;
import cl.duoc.pixelzone.repository.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Pruebas de las reglas de negocio de productos y órdenes contra la base H2.
 * Cada prueba corre en una transacción que se revierte al terminar.
 */
@SpringBootTest
@Transactional
class ReglasNegocioTest {

    private static final String CLIENTE = "cliente@gmail.com";

    @Autowired ProductoService productoService;
    @Autowired OrdenService ordenService;
    @Autowired ProductoRepository productos;
    @Autowired ComunaRepository comunas;

    private Producto producto;
    private Long comunaId;

    @BeforeEach
    void preparar() {
        producto = productos.findAll().stream().filter(p -> p.getStock() >= 3 && p.getPrecioFinal().signum() > 0)
                .findFirst().orElseThrow();
        comunaId = comunas.findAll().get(0).getId();
    }

    private OrdenRequest orden(OrdenRequest.Item... items) {
        return new OrdenRequest(List.of(items), "Los Carrera 555", comunaId);
    }

    private ProductoRequest producto(String codigo, String precio, String oferta) {
        return new ProductoRequest(codigo, "Juego de prueba", "Descripción", new BigDecimal(precio),
                oferta == null ? null : new BigDecimal(oferta), 10, 2, producto.getCategoria().getId(), null);
    }

    @Test
    void comprarDescuentaStockYCalculaElTotal() {
        int stockInicial = producto.getStock();

        OrdenResponse r = ordenService.crear(orden(new OrdenRequest.Item(producto.getId(), 2)), CLIENTE);

        assertThat(r.estado()).isEqualTo(EstadoOrden.PAGADA);
        assertThat(r.total()).isEqualByComparingTo(producto.getPrecioFinal().multiply(BigDecimal.valueOf(2)));
        assertThat(productos.findById(producto.getId()).orElseThrow().getStock()).isEqualTo(stockInicial - 2);
    }

    @Test
    void noSePuedeComprarMasQueElStock() {
        int stock = producto.getStock();
        assertThatThrownBy(() -> ordenService.crear(orden(new OrdenRequest.Item(producto.getId(), stock + 1)), CLIENTE))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("No hay stock suficiente");
    }

    @Test
    void unProductoNoPuedeRepetirseEnLaOrden() {
        assertThatThrownBy(() -> ordenService.crear(orden(
                new OrdenRequest.Item(producto.getId(), 1), new OrdenRequest.Item(producto.getId(), 1)), CLIENTE))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("repetido");
    }

    @Test
    void rechazarDevuelveElStockUnaSolaVez() {
        int stockInicial = producto.getStock();
        Long id = ordenService.crear(orden(new OrdenRequest.Item(producto.getId(), 2)), CLIENTE).id();

        ordenService.cambiarEstado(id, EstadoOrden.RECHAZADA);
        ordenService.cambiarEstado(id, EstadoOrden.RECHAZADA);

        assertThat(productos.findById(producto.getId()).orElseThrow().getStock()).isEqualTo(stockInicial);
        assertThat(ordenService.obtener(id).estado()).isEqualTo(EstadoOrden.RECHAZADA);
    }

    @Test
    void ordenInexistenteDaRecursoNoEncontrado() {
        assertThatThrownBy(() -> ordenService.obtener(999_999L)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void elCodigoDeProductoEsUnico() {
        assertThatThrownBy(() -> productoService.crear(producto(producto.getCodigo(), "19990", null)))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("código");
    }

    @Test
    void laOfertaNoPuedeSuperarElPrecio() {
        assertThatThrownBy(() -> productoService.crear(producto("PZ-TEST-1", "19990", "25990")))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("oferta");
    }

    @Test
    void crearYActualizarUnProductoValido() {
        Producto creado = productoService.crear(producto("  PZ-TEST-2 ", "19990", "14990"));
        assertThat(creado.getCodigo()).isEqualTo("PZ-TEST-2");
        assertThat(productoService.ofertas()).extracting(Producto::getCodigo).contains("PZ-TEST-2");

        Producto editado = productoService.actualizar(creado.getId(), producto("PZ-TEST-2", "17990", null));
        assertThat(editado.getPrecio()).isEqualByComparingTo("17990");
        assertThat(editado.getPrecioOferta()).isNull();
    }

    @Test
    void stockCriticoSoloIncluyeProductosConAlerta() {
        assertThat(productoService.stockCritico()).allMatch(Producto::isAlertaStock);
    }
}

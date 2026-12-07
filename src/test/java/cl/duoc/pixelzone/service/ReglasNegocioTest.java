package cl.duoc.pixelzone.service;

import cl.duoc.pixelzone.dto.OrdenRequest;
import cl.duoc.pixelzone.dto.OrdenResponse;
import cl.duoc.pixelzone.dto.ProductoRequest;
import cl.duoc.pixelzone.exception.RecursoNoEncontradoException;
import cl.duoc.pixelzone.exception.ReglaNegocioException;
import cl.duoc.pixelzone.model.EstadoOrden;
import cl.duoc.pixelzone.model.MetodoEntrega;
import org.springframework.security.access.AccessDeniedException;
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
        BigDecimal subtotal = producto.getPrecioFinal().multiply(BigDecimal.valueOf(2));
        assertThat(r.subtotal()).isEqualByComparingTo(subtotal);
        assertThat(r.total()).isEqualByComparingTo(subtotal.add(r.costoEnvio()));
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

    @Test
    void despachoCobraEnvioBajoElMontoMinimoYRetiroEsGratis() {
        assertThat(OrdenService.costoEnvio(MetodoEntrega.DESPACHO, new BigDecimal("10000"))).isEqualByComparingTo("3990");
        assertThat(OrdenService.costoEnvio(MetodoEntrega.DESPACHO, new BigDecimal("50000"))).isEqualByComparingTo("0");
        assertThat(OrdenService.costoEnvio(MetodoEntrega.RETIRO_TIENDA, new BigDecimal("10000"))).isEqualByComparingTo("0");
    }

    @Test
    void retiroEnTiendaNoSumaEnvioAlTotal() {
        OrdenRequest req = new OrdenRequest(List.of(new OrdenRequest.Item(producto.getId(), 1)), "Los Carrera 555",
                comunaId, MetodoEntrega.RETIRO_TIENDA);
        OrdenResponse r = ordenService.crear(req, CLIENTE);
        assertThat(r.metodoEntrega()).isEqualTo(MetodoEntrega.RETIRO_TIENDA);
        assertThat(r.costoEnvio()).isEqualByComparingTo("0");
        assertThat(r.total()).isEqualByComparingTo(producto.getPrecioFinal());
    }

    @Test
    void cuponValidoDescuentaDelSubtotalYQuedaEnLaOrden() {
        OrdenRequest req = new OrdenRequest(List.of(new OrdenRequest.Item(producto.getId(), 1)), "Los Carrera 555",
                comunaId, MetodoEntrega.RETIRO_TIENDA, "duoc10");
        OrdenResponse r = ordenService.crear(req, CLIENTE);
        BigDecimal subtotal = producto.getPrecioFinal();
        BigDecimal descuento = subtotal.multiply(BigDecimal.TEN).divide(BigDecimal.valueOf(100), 0, java.math.RoundingMode.DOWN);
        assertThat(r.codigoCupon()).isEqualTo("DUOC10");
        assertThat(r.subtotal()).isEqualByComparingTo(subtotal);
        assertThat(r.descuento()).isEqualByComparingTo(descuento);
        assertThat(r.total()).isEqualByComparingTo(subtotal.subtract(descuento));
    }

    @Test
    void cuponInexistenteRechazaLaOrden() {
        assertThatThrownBy(() -> ordenService.crear(new OrdenRequest(List.of(new OrdenRequest.Item(producto.getId(), 1)),
                "Los Carrera 555", comunaId, null, "NOEXISTE"), CLIENTE))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessageContaining("Cupón no encontrado");
    }

    @Test
    void clienteCancelaSuOrdenYRecuperaElStock() {
        int stockInicial = producto.getStock();
        Long id = ordenService.crear(orden(new OrdenRequest.Item(producto.getId(), 2)), CLIENTE).id();

        OrdenResponse cancelada = ordenService.cancelarPorCliente(id, CLIENTE);

        assertThat(cancelada.estado()).isEqualTo(EstadoOrden.CANCELADA);
        assertThat(productos.findById(producto.getId()).orElseThrow().getStock()).isEqualTo(stockInicial);
    }

    @Test
    void noSePuedeCancelarUnaOrdenAjenaNiUnaYaEnviada() {
        Long id = ordenService.crear(orden(new OrdenRequest.Item(producto.getId(), 1)), CLIENTE).id();
        assertThatThrownBy(() -> ordenService.cancelarPorCliente(id, "otro@gmail.com"))
                .isInstanceOf(AccessDeniedException.class);

        ordenService.cambiarEstado(id, EstadoOrden.ENVIADA);
        assertThatThrownBy(() -> ordenService.cancelarPorCliente(id, CLIENTE))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("no han sido enviadas");
    }

    @Test
    void unaOrdenAnuladaNoPuedeReactivarse() {
        Long id = ordenService.crear(orden(new OrdenRequest.Item(producto.getId(), 1)), CLIENTE).id();
        ordenService.cambiarEstado(id, EstadoOrden.RECHAZADA);
        assertThatThrownBy(() -> ordenService.cambiarEstado(id, EstadoOrden.ENVIADA))
                .isInstanceOf(ReglaNegocioException.class);
    }
}

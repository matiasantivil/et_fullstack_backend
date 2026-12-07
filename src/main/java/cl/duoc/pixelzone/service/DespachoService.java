package cl.duoc.pixelzone.service;

import cl.duoc.pixelzone.exception.RecursoNoEncontradoException;
import cl.duoc.pixelzone.exception.ReglaNegocioException;
import cl.duoc.pixelzone.model.*;
import cl.duoc.pixelzone.repository.DespachoRepository;
import cl.duoc.pixelzone.repository.OrdenRepository;
import cl.duoc.pixelzone.repository.UsuarioRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Microservicio de Despachos: cotiza el costo de envío y entrega el seguimiento de una orden.
 * Usa las mismas reglas de costo que el checkout ({@link OrdenService#costoEnvio}).
 */
@Service
public class DespachoService {

    public record Cotizacion(MetodoEntrega metodo, BigDecimal subtotal, BigDecimal costoEnvio, BigDecimal total,
                             BigDecimal faltaParaEnvioGratis) {
    }

    public record Etapa(String nombre, boolean completada) {
    }

    public record Seguimiento(Long ordenId, EstadoOrden estado, MetodoEntrega metodoEntrega, String direccion,
                              String comuna, String empresa, String codigoSeguimiento, LocalDate fechaEstimada,
                              List<Etapa> etapas) {
    }

    private final DespachoRepository despachos;
    private final OrdenRepository ordenes;
    private final UsuarioRepository usuarios;

    public DespachoService(DespachoRepository despachos, OrdenRepository ordenes, UsuarioRepository usuarios) {
        this.despachos = despachos;
        this.ordenes = ordenes;
        this.usuarios = usuarios;
    }

    public Cotizacion cotizar(MetodoEntrega metodo, BigDecimal subtotal) {
        if (subtotal.signum() < 0) throw new ReglaNegocioException("El subtotal no puede ser negativo");
        BigDecimal envio = OrdenService.costoEnvio(metodo, subtotal);
        BigDecimal falta = metodo == MetodoEntrega.DESPACHO
                ? BigDecimal.valueOf(OrdenService.ENVIO_GRATIS_DESDE).subtract(subtotal).max(BigDecimal.ZERO)
                : BigDecimal.ZERO;
        return new Cotizacion(metodo, subtotal, envio, subtotal.add(envio), falta);
    }

    @Transactional(readOnly = true)
    public Seguimiento seguimiento(Long ordenId, String correo) {
        Orden o = orden(ordenId);
        Usuario u = usuarios.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
        if (u.getRol() == Rol.CLIENTE && !o.getUsuario().getId().equals(u.getId())) {
            throw new AccessDeniedException("La orden pertenece a otro usuario");
        }
        return armar(o, despachos.findByOrdenId(ordenId).orElse(null));
    }

    /** El ADMINISTRADOR registra la empresa de transporte y el código de seguimiento de una orden con despacho. */
    @Transactional
    public Seguimiento registrar(Long ordenId, String empresa, String codigo, LocalDate fechaEstimada) {
        Orden o = orden(ordenId);
        if (o.getMetodoEntrega() == MetodoEntrega.RETIRO_TIENDA) {
            throw new ReglaNegocioException("La orden es para retiro en tienda: no tiene despacho");
        }
        if (o.getEstado().esAnulada()) throw new ReglaNegocioException("La orden está anulada");
        Despacho d = despachos.findByOrdenId(ordenId).orElseGet(() -> Despacho.builder().orden(o).build());
        d.setEmpresa(empresa.trim());
        d.setCodigoSeguimiento(codigo.trim().toUpperCase());
        d.setFechaEstimada(fechaEstimada);
        d.setActualizado(LocalDateTime.now());
        return armar(o, despachos.save(d));
    }

    private Seguimiento armar(Orden o, Despacho d) {
        EstadoOrden e = o.getEstado();
        List<Etapa> etapas = new ArrayList<>();
        etapas.add(new Etapa("Pago confirmado", true));
        if (e.esAnulada()) {
            etapas.add(new Etapa(e == EstadoOrden.CANCELADA ? "Cancelada por el cliente" : "Rechazada por la tienda", true));
        } else {
            boolean retiro = o.getMetodoEntrega() == MetodoEntrega.RETIRO_TIENDA;
            etapas.add(new Etapa(retiro ? "Lista para retiro" : "En camino",
                    e == EstadoOrden.ENVIADA || e == EstadoOrden.ENTREGADA));
            etapas.add(new Etapa("Entregada", e == EstadoOrden.ENTREGADA));
        }
        return new Seguimiento(o.getId(), e, o.getMetodoEntrega(), o.getDireccionEnvio(),
                o.getComuna() != null ? o.getComuna().getNombre() : null,
                d != null ? d.getEmpresa() : null, d != null ? d.getCodigoSeguimiento() : null,
                d != null ? d.getFechaEstimada() : null, etapas);
    }

    private Orden orden(Long id) {
        return ordenes.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Orden no encontrada"));
    }
}

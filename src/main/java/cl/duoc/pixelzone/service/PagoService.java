package cl.duoc.pixelzone.service;

import cl.duoc.pixelzone.exception.RecursoNoEncontradoException;
import cl.duoc.pixelzone.exception.ReglaNegocioException;
import cl.duoc.pixelzone.model.*;
import cl.duoc.pixelzone.repository.OrdenRepository;
import cl.duoc.pixelzone.repository.PagoRepository;
import cl.duoc.pixelzone.repository.UsuarioRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Microservicio de Pagos con una pasarela simulada.
 * <ul>
 *   <li>El dueño de la orden (o el ADMINISTRADOR) registra el pago por el total de la orden.</li>
 *   <li>Una orden anulada no se puede pagar y una orden no admite dos pagos aprobados.</li>
 *   <li>Tarjeta de prueba: un número terminado en 0000 simula un rechazo del banco.</li>
 *   <li>Solo se guardan los últimos 4 dígitos de la tarjeta.</li>
 *   <li>El ADMINISTRADOR puede reembolsar un pago aprobado de una orden anulada.</li>
 * </ul>
 */
@Service
public class PagoService {

    public record PagoResponse(Long id, Long ordenId, BigDecimal monto, MedioPago medio, EstadoPago estado,
                               String codigoAutorizacion, String ultimosDigitos, LocalDateTime fecha) {
        static PagoResponse de(Pago p) {
            return new PagoResponse(p.getId(), p.getOrden().getId(), p.getMonto(), p.getMedio(), p.getEstado(),
                    p.getCodigoAutorizacion(), p.getUltimosDigitos(), p.getFecha());
        }
    }

    private final PagoRepository pagos;
    private final OrdenRepository ordenes;
    private final UsuarioRepository usuarios;

    public PagoService(PagoRepository pagos, OrdenRepository ordenes, UsuarioRepository usuarios) {
        this.pagos = pagos;
        this.ordenes = ordenes;
        this.usuarios = usuarios;
    }

    @Transactional
    public PagoResponse pagar(Long ordenId, MedioPago medio, String numeroTarjeta, String correo) {
        Orden orden = orden(ordenId);
        verificarAcceso(orden, correo);
        if (orden.getEstado().esAnulada()) throw new ReglaNegocioException("No se puede pagar una orden anulada");
        if (pagos.existsByOrdenIdAndEstado(ordenId, EstadoPago.APROBADO)) {
            throw new ReglaNegocioException("La orden ya tiene un pago aprobado");
        }
        String digitos = null;
        if (medio != MedioPago.TRANSFERENCIA) {
            String limpio = numeroTarjeta == null ? "" : numeroTarjeta.replaceAll("\\D", "");
            if (limpio.length() < 13 || limpio.length() > 19) {
                throw new ReglaNegocioException("El número de tarjeta debe tener entre 13 y 19 dígitos");
            }
            digitos = limpio.substring(limpio.length() - 4);
        }
        boolean aprobado = !"0000".equals(digitos);
        Pago pago = Pago.builder().orden(orden).monto(orden.getTotal()).medio(medio)
                .estado(aprobado ? EstadoPago.APROBADO : EstadoPago.RECHAZADO)
                .codigoAutorizacion(aprobado ? "AUT-" + ThreadLocalRandom.current().nextInt(100000, 999999) : null)
                .ultimosDigitos(digitos).fecha(LocalDateTime.now()).build();
        return PagoResponse.de(pagos.save(pago));
    }

    @Transactional(readOnly = true)
    public List<PagoResponse> deOrden(Long ordenId, String correo) {
        verificarAcceso(orden(ordenId), correo);
        return pagos.findByOrdenIdOrderByFechaDesc(ordenId).stream().map(PagoResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public List<PagoResponse> listar() {
        return pagos.findAllByOrderByFechaDesc().stream().map(PagoResponse::de).toList();
    }

    @Transactional
    public PagoResponse reembolsar(Long pagoId) {
        Pago p = pagos.findById(pagoId).orElseThrow(() -> new RecursoNoEncontradoException("Pago no encontrado"));
        if (p.getEstado() != EstadoPago.APROBADO) throw new ReglaNegocioException("Solo se reembolsan pagos aprobados");
        if (!p.getOrden().getEstado().esAnulada()) {
            throw new ReglaNegocioException("Primero se debe cancelar o rechazar la orden");
        }
        p.setEstado(EstadoPago.REEMBOLSADO);
        return PagoResponse.de(pagos.save(p));
    }

    private Orden orden(Long id) {
        return ordenes.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Orden no encontrada"));
    }

    /** El dueño de la orden, el ADMINISTRADOR y el VENDEDOR (solo lectura en el controlador) pueden verla. */
    private void verificarAcceso(Orden orden, String correo) {
        Usuario u = usuarios.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
        boolean esDueno = orden.getUsuario().getId().equals(u.getId());
        if (!esDueno && u.getRol() == Rol.CLIENTE) throw new AccessDeniedException("La orden pertenece a otro usuario");
    }
}

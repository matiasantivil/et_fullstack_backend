package cl.duoc.pixelzone.service;

import cl.duoc.pixelzone.exception.RecursoNoEncontradoException;
import cl.duoc.pixelzone.exception.ReglaNegocioException;
import cl.duoc.pixelzone.model.Cupon;
import cl.duoc.pixelzone.repository.CuponRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

/**
 * Microservicio de Cupones de descuento.
 * El ADMINISTRADOR los crea y administra; cualquier usuario puede validar un código para ver el descuento
 * que obtendría sobre el subtotal de su carrito.
 */
@Service
public class CuponService {

    public record CuponDatos(String codigo, Integer porcentaje, BigDecimal montoMinimo, LocalDate vence, Boolean activo) {
    }

    public record ValidacionCupon(String codigo, Integer porcentaje, BigDecimal subtotal, BigDecimal descuento,
                                  BigDecimal totalConDescuento) {
    }

    private final CuponRepository cupones;

    public CuponService(CuponRepository cupones) {
        this.cupones = cupones;
    }

    @Transactional(readOnly = true)
    public List<Cupon> listar() {
        return cupones.findAll();
    }

    @Transactional
    public Cupon crear(CuponDatos d) {
        String codigo = d.codigo().trim().toUpperCase();
        if (cupones.existsByCodigoIgnoreCase(codigo)) throw new ReglaNegocioException("El código de cupón ya existe");
        Cupon c = new Cupon();
        c.setCodigo(codigo);
        copiar(d, c);
        return cupones.save(c);
    }

    @Transactional
    public Cupon actualizar(Long id, CuponDatos d) {
        Cupon c = buscar(id);
        String codigo = d.codigo().trim().toUpperCase();
        if (!codigo.equalsIgnoreCase(c.getCodigo()) && cupones.existsByCodigoIgnoreCase(codigo)) {
            throw new ReglaNegocioException("El código de cupón ya existe");
        }
        c.setCodigo(codigo);
        copiar(d, c);
        return cupones.save(c);
    }

    @Transactional
    public void eliminar(Long id) {
        cupones.delete(buscar(id));
    }

    /** Calcula el descuento de un cupón sobre un subtotal. Lanza 404 si no existe y 409 si no se puede usar. */
    @Transactional(readOnly = true)
    public ValidacionCupon validar(String codigo, BigDecimal subtotal) {
        Cupon c = cupones.findByCodigoIgnoreCase(codigo.trim())
                .orElseThrow(() -> new RecursoNoEncontradoException("Cupón no encontrado"));
        if (!c.estaVigente(LocalDate.now())) throw new ReglaNegocioException("El cupón no está vigente");
        if (subtotal.compareTo(c.getMontoMinimo()) < 0) {
            throw new ReglaNegocioException("El cupón requiere una compra mínima de $" + c.getMontoMinimo().toBigInteger());
        }
        BigDecimal descuento = subtotal.multiply(BigDecimal.valueOf(c.getPorcentaje()))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.DOWN);
        return new ValidacionCupon(c.getCodigo(), c.getPorcentaje(), subtotal, descuento, subtotal.subtract(descuento));
    }

    private Cupon buscar(Long id) {
        return cupones.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Cupón no encontrado"));
    }

    private void copiar(CuponDatos d, Cupon c) {
        c.setPorcentaje(d.porcentaje());
        c.setMontoMinimo(d.montoMinimo() != null ? d.montoMinimo() : BigDecimal.ZERO);
        c.setVence(d.vence());
        c.setActivo(d.activo() == null || d.activo());
    }
}

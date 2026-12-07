package cl.duoc.pixelzone.service;

import cl.duoc.pixelzone.exception.RecursoNoEncontradoException;
import cl.duoc.pixelzone.exception.ReglaNegocioException;
import cl.duoc.pixelzone.model.Articulo;
import cl.duoc.pixelzone.repository.ArticuloRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Microservicio de Blog: artículos y noticias de la tienda. Lectura pública; el ADMINISTRADOR los publica. */
@Service
public class BlogService {

    public record ArticuloDatos(String slug, String titulo, LocalDate fecha, String imagen, String resumen, String intro,
                                String subtitulo, List<String> puntos, String cierreTitulo, String cierre) {
    }

    private final ArticuloRepository articulos;

    public BlogService(ArticuloRepository articulos) {
        this.articulos = articulos;
    }

    @Transactional(readOnly = true)
    public List<Articulo> listar() {
        return articulos.findAllByOrderByFechaDesc();
    }

    @Transactional(readOnly = true)
    public Articulo obtener(String slug) {
        return articulos.findBySlug(slug).orElseThrow(() -> new RecursoNoEncontradoException("Artículo no encontrado"));
    }

    @Transactional
    public Articulo crear(ArticuloDatos d) {
        String slug = d.slug().trim().toLowerCase();
        if (articulos.existsBySlug(slug)) throw new ReglaNegocioException("Ya existe un artículo con ese slug");
        Articulo a = new Articulo();
        a.setSlug(slug);
        copiar(d, a);
        return articulos.save(a);
    }

    @Transactional
    public Articulo actualizar(String slug, ArticuloDatos d) {
        Articulo a = obtener(slug);
        String nuevoSlug = d.slug().trim().toLowerCase();
        if (!nuevoSlug.equals(a.getSlug()) && articulos.existsBySlug(nuevoSlug)) {
            throw new ReglaNegocioException("Ya existe un artículo con ese slug");
        }
        a.setSlug(nuevoSlug);
        copiar(d, a);
        return articulos.save(a);
    }

    @Transactional
    public void eliminar(String slug) {
        articulos.delete(obtener(slug));
    }

    private void copiar(ArticuloDatos d, Articulo a) {
        a.setTitulo(d.titulo().trim());
        a.setFecha(d.fecha() != null ? d.fecha() : LocalDate.now());
        a.setImagen(d.imagen());
        a.setResumen(d.resumen().trim());
        a.setIntro(d.intro());
        a.setSubtitulo(d.subtitulo());
        a.setPuntos(d.puntos() != null ? new ArrayList<>(d.puntos()) : new ArrayList<>());
        a.setCierreTitulo(d.cierreTitulo());
        a.setCierre(d.cierre());
    }
}

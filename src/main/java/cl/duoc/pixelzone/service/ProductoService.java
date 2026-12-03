package cl.duoc.pixelzone.service;

import cl.duoc.pixelzone.dto.ProductoRequest;
import cl.duoc.pixelzone.exception.RecursoNoEncontradoException;
import cl.duoc.pixelzone.exception.ReglaNegocioException;
import cl.duoc.pixelzone.model.Producto;
import cl.duoc.pixelzone.repository.CategoriaRepository;
import cl.duoc.pixelzone.repository.OrdenRepository;
import cl.duoc.pixelzone.repository.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ProductoService {

    private final ProductoRepository productos;
    private final CategoriaRepository categorias;
    private final OrdenRepository ordenes;

    public ProductoService(ProductoRepository productos, CategoriaRepository categorias, OrdenRepository ordenes) {
        this.productos = productos;
        this.categorias = categorias;
        this.ordenes = ordenes;
    }

    @Transactional(readOnly = true)
    public List<Producto> listar(Long categoriaId) {
        return categoriaId == null ? productos.findAll() : productos.findByCategoriaIdOrderByNombre(categoriaId);
    }

    @Transactional(readOnly = true)
    public List<Producto> ofertas() {
        return productos.findByPrecioOfertaIsNotNullOrderByNombre();
    }

    @Transactional(readOnly = true)
    public List<Producto> stockCritico() {
        return productos.findAll().stream().filter(Producto::isAlertaStock).toList();
    }

    @Transactional(readOnly = true)
    public Producto obtener(Long id) {
        return productos.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Producto no encontrado"));
    }

    public Producto crear(ProductoRequest req) {
        if (productos.existsByCodigo(req.codigo().trim())) throw new ReglaNegocioException("Ya existe un producto con ese código");
        Producto p = new Producto();
        copiar(req, p);
        return productos.save(p);
    }

    public Producto actualizar(Long id, ProductoRequest req) {
        Producto p = obtener(id);
        if (!p.getCodigo().equals(req.codigo().trim()) && productos.existsByCodigo(req.codigo().trim())) {
            throw new ReglaNegocioException("Ya existe un producto con ese código");
        }
        copiar(req, p);
        return p;
    }

    public void eliminar(Long id) {
        // Un producto que ya aparece en órdenes no se borra para no perder el historial de ventas.
        if (ordenes.existsByDetallesProductoId(id)) {
            throw new ReglaNegocioException("No se puede eliminar un producto que ya tiene órdenes; deja su stock en 0");
        }
        productos.delete(obtener(id));
    }

    private void copiar(ProductoRequest req, Producto p) {
        if (req.precioOferta() != null && req.precioOferta().compareTo(req.precio()) > 0) {
            throw new ReglaNegocioException("El precio de oferta no puede ser mayor al precio normal");
        }
        p.setCodigo(req.codigo().trim());
        p.setNombre(req.nombre().trim());
        p.setDescripcion(req.descripcion());
        p.setPrecio(req.precio());
        p.setPrecioOferta(req.precioOferta());
        p.setStock(req.stock());
        p.setStockCritico(req.stockCritico());
        p.setImagen(req.imagen());
        p.setCategoria(categorias.findById(req.categoriaId())
                .orElseThrow(() -> new RecursoNoEncontradoException("La categoría no existe")));
    }
}

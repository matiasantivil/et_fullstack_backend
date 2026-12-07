package cl.duoc.pixelzone.config;

import cl.duoc.pixelzone.model.*;
import cl.duoc.pixelzone.repository.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Carga regiones, comunas, categorías, productos, usuarios, artículos del blog y cupones de prueba la primera vez que se inicia la API. */
@Component
public class DatosIniciales implements CommandLineRunner {

    private final RegionRepository regiones;
    private final ComunaRepository comunas;
    private final CategoriaRepository categorias;
    private final ProductoRepository productos;
    private final UsuarioRepository usuarios;
    private final OrdenRepository ordenes;
    private final PasswordEncoder encoder;
    private final ArticuloRepository articulos;
    private final CuponRepository cupones;

    public DatosIniciales(RegionRepository regiones, ComunaRepository comunas, CategoriaRepository categorias,
                          ProductoRepository productos, UsuarioRepository usuarios, OrdenRepository ordenes,
                          PasswordEncoder encoder, ArticuloRepository articulos, CuponRepository cupones) {
        this.regiones = regiones;
        this.comunas = comunas;
        this.categorias = categorias;
        this.productos = productos;
        this.usuarios = usuarios;
        this.ordenes = ordenes;
        this.encoder = encoder;
        this.articulos = articulos;
        this.cupones = cupones;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (regiones.count() == 0) cargarRegiones();
        if (productos.count() == 0) cargarProductos();
        if (usuarios.count() == 0) cargarUsuariosYOrden();
        if (articulos.count() == 0) cargarBlog();
        if (cupones.count() == 0) cargarCupones();
    }

    private void cargarBlog() {
        articulos.save(Articulo.builder().slug("regreso-retro-gaming").titulo("El regreso del retro gaming")
                .fecha(LocalDate.of(2026, 11, 18)).imagen("/img/blog/blog-1.svg")
                .resumen("Por qué los juegos con estética de 8 y 16 bits vuelven a ser tendencia y cuáles recomendamos para empezar.")
                .intro("Hace unos años parecía que los gráficos realistas eran el único camino. Sin embargo, los juegos con estética pixel art se han convertido en algunos de los más vendidos del año. ¿La razón? Ofrecen mecánicas simples de aprender pero difíciles de dominar, y funcionan en casi cualquier equipo.")
                .subtitulo("Tres motivos del éxito")
                .puntos(new java.util.ArrayList<>(List.of(
                        "Nostalgia: quienes crecieron con consolas de 16 bits quieren compartir esa experiencia.",
                        "Desarrollo independiente: equipos pequeños pueden crear juegos completos con presupuestos acotados.",
                        "Partidas cortas: ideales para jugar en el transporte o entre clases.")))
                .cierreTitulo("Nuestra recomendación")
                .cierre("Si quieres partir, prueba Sombras del Bosque, una aventura narrativa ambientada en el sur de Chile, o Arena Libre, que además es gratuito.")
                .build());
        articulos.save(Articulo.builder().slug("esports-chile-primer-paso").titulo("eSports en Chile: cómo dar el primer paso")
                .fecha(LocalDate.of(2026, 11, 25)).imagen("/img/blog/blog-2.svg")
                .resumen("Torneos universitarios, ligas locales y consejos para armar tu equipo competitivo.")
                .intro("Los deportes electrónicos crecen cada año en Chile. Ya existen ligas universitarias, torneos regionales y equipos profesionales que compiten en Latinoamérica.")
                .subtitulo("Cómo empezar")
                .puntos(new java.util.ArrayList<>(List.of(
                        "Elige un juego competitivo que disfrutes y practica a diario en partidas clasificatorias.",
                        "Únete a la liga de tu institución: muchas sedes de educación superior organizan torneos internos.",
                        "Arma un equipo con roles claros y revisen juntos las grabaciones de sus partidas.",
                        "Cuida tu salud: pausas activas, buena postura y horas de sueño.")))
                .cierreTitulo("Juegos ideales para competir")
                .cierre("En PixelZone encontrarás Fútbol Total 26 y Galaxia Rota, dos títulos con modos en línea y comunidades activas.")
                .build());
    }

    private void cargarCupones() {
        cupones.save(Cupon.builder().codigo("DUOC10").porcentaje(10).montoMinimo(BigDecimal.ZERO).activo(true).build());
        cupones.save(Cupon.builder().codigo("PIXEL20").porcentaje(20).montoMinimo(BigDecimal.valueOf(40000)).activo(true).build());
    }

    private void cargarRegiones() throws Exception {
        JsonNode datos = new ObjectMapper().readTree(new ClassPathResource("datos/regiones.json").getInputStream());
        Map<Long, Region> mapa = new HashMap<>();
        datos.get("regiones").forEach(r -> mapa.put(r.get("id").asLong(),
                regiones.save(new Region(r.get("id").asLong(), r.get("nombre").asText()))));
        datos.get("comunas").forEach(c -> comunas.save(new Comuna(c.get("id").asLong(), c.get("nombre").asText(),
                mapa.get(c.get("id_region").asLong()))));
    }

    private void cargarProductos() {
        Map<String, Categoria> cat = new HashMap<>();
        for (String n : List.of("Acción", "Aventura", "Estrategia", "Deportes")) cat.put(n, categorias.save(new Categoria(null, n)));
        Object[][] filas = {
                {"PZ-001", "Galaxia Rota", "Acción", 29990, null, 15, 5, "Shooter espacial cooperativo para hasta 4 jugadores. Defiende la última estación orbital en campañas que cambian en cada partida."},
                {"PZ-002", "Reino de Ceniza", "Aventura", 34990, 27990, 8, 3, "Aventura de mundo abierto con más de 60 horas de historia, combates tácticos y un reino que reacciona a tus decisiones."},
                {"PZ-003", "Imperio de Hierro", "Estrategia", 24990, null, 20, 5, "Estrategia por turnos: administra recursos, negocia alianzas y conquista un continente en partidas de una tarde."},
                {"PZ-004", "Fútbol Total 26", "Deportes", 39990, null, 4, 5, "Simulador de fútbol con ligas sudamericanas, modo carrera y partidos en línea de 11 contra 11."},
                {"PZ-005", "Sombras del Bosque", "Aventura", 19990, 14990, 12, 4, "Aventura narrativa de misterio ambientada en el sur de Chile. Resuelve acertijos y descubre qué ocultan los árboles."},
                {"PZ-006", "Circuito Turbo", "Deportes", 14990, null, 0, 2, "Carreras arcade con 30 pistas, pantalla dividida local y editor de circuitos."},
                {"PZ-007", "Arena Libre", "Acción", 0, null, 999, 0, "Juego de peleas por equipos gratuito. Descárgalo sin costo y únete a la temporada competitiva."},
                {"PZ-008", "Ciudad en Pausa", "Estrategia", 17990, 12990, 9, 3, "Construye y gestiona una ciudad sostenible: transporte, energía y felicidad de los vecinos en equilibrio."},
        };
        for (Object[] f : filas) {
            productos.save(Producto.builder().codigo((String) f[0]).nombre((String) f[1]).categoria(cat.get((String) f[2]))
                    .precio(BigDecimal.valueOf((Integer) f[3]))
                    .precioOferta(f[4] == null ? null : BigDecimal.valueOf((Integer) f[4]))
                    .stock((Integer) f[5]).stockCritico((Integer) f[6]).descripcion((String) f[7])
                    .imagen("/img/productos/" + ((String) f[0]).toLowerCase() + ".svg").build());
        }
    }

    private void cargarUsuariosYOrden() {
        Usuario admin = usuarios.save(usuario("190110222", "Ana", "Rojas Pérez", "admin@duoc.cl", "admin123", Rol.ADMINISTRADOR, 1009L, "Av. Vicuña Mackenna 4917"));
        usuarios.save(usuario("123456785", "Bruno", "Soto Díaz", "vendedor@duoc.cl", "vende123", Rol.VENDEDOR, 6001L, "Calle Prat 120"));
        Usuario cliente = usuarios.save(usuario("111111111", "Carla", "Muñoz Vera", "cliente@gmail.com", "cliente1", Rol.CLIENTE, 9001L, "Los Carrera 555"));
        admin.setFechaNacimiento(LocalDate.of(1998, 4, 12));

        Producto p = productos.findByCodigo("PZ-003").orElseThrow();
        Orden o = Orden.builder().fecha(LocalDateTime.now().minusDays(3)).usuario(cliente)
                .direccionEnvio(cliente.getDireccion()).comuna(cliente.getComuna())
                .estado(EstadoOrden.ENVIADA).total(p.getPrecio()).build();
        o.getDetalles().add(DetalleOrden.builder().orden(o).producto(p).cantidad(1).precioUnitario(p.getPrecio()).build());
        ordenes.save(o);
    }

    private Usuario usuario(String run, String nombre, String apellidos, String correo, String clave, Rol rol, Long comuna, String dir) {
        return Usuario.builder().run(run).nombre(nombre).apellidos(apellidos).correo(correo)
                .password(encoder.encode(clave)).rol(rol).comuna(comunas.findById(comuna).orElse(null)).direccion(dir).build();
    }
}

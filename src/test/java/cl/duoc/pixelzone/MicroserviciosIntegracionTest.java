package cl.duoc.pixelzone;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Pruebas de integración de los microservicios agregados (blog, reseñas, favoritos, cupones, carrito, pagos, despachos, reportes e inventario). */
@SpringBootTest
@AutoConfigureMockMvc
class MicroserviciosIntegracionTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;

    private String token(String correo, String clave) throws Exception {
        String r = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + correo + "\",\"password\":\"" + clave + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(r).get("accessToken").asText();
    }

    private String bearer(String correo, String clave) throws Exception {
        return "Bearer " + token(correo, clave);
    }

    @Test
    void swaggerPublicaUnGrupoPorMicroservicio() throws Exception {
        mvc.perform(get("/v3/api-docs/swagger-config")).andExpect(status().isOk())
                .andExpect(jsonPath("$.urls.length()").value(17));
        mvc.perform(get("/v3/api-docs/13-pagos")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/pagos']").exists());
    }

    @Test
    void blogEsPublicoYSoloAdminPublica() throws Exception {
        mvc.perform(get("/api/v1/blog")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(greaterThanOrEqualTo(2)));
        mvc.perform(get("/api/v1/blog/regreso-retro-gaming")).andExpect(status().isOk())
                .andExpect(jsonPath("$.puntos.length()").value(3));
        mvc.perform(get("/api/v1/blog/no-existe")).andExpect(status().isNotFound());
        String nuevo = "{\"slug\":\"nuevo-lanzamiento\",\"titulo\":\"Nuevo\",\"resumen\":\"Resumen\"}";
        mvc.perform(post("/api/v1/blog").header("Authorization", bearer("cliente@gmail.com", "cliente1"))
                .contentType(MediaType.APPLICATION_JSON).content(nuevo)).andExpect(status().isForbidden());
        String admin = bearer("admin@duoc.cl", "admin123");
        mvc.perform(post("/api/v1/blog").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON).content(nuevo))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/blog").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON).content(nuevo))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/v1/blog/nuevo-lanzamiento").header("Authorization", admin)).andExpect(status().isNoContent());
    }

    @Test
    void soloQuienComproPuedeResenarUnaVez() throws Exception {
        String cliente = bearer("cliente@gmail.com", "cliente1");
        // El cliente de prueba compró "Imperio de Hierro" (producto 3) pero no "Galaxia Rota" (producto 1)
        mvc.perform(post("/api/v1/resenas/producto/1").header("Authorization", cliente)
                .contentType(MediaType.APPLICATION_JSON).content("{\"calificacion\":5}")).andExpect(status().isConflict());
        mvc.perform(post("/api/v1/resenas/producto/3").header("Authorization", cliente)
                .contentType(MediaType.APPLICATION_JSON).content("{\"calificacion\":6}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/resenas/producto/3").header("Authorization", cliente)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"calificacion\":4,\"comentario\":\"Muy bueno\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.calificacion").value(4));
        mvc.perform(post("/api/v1/resenas/producto/3").header("Authorization", cliente)
                .contentType(MediaType.APPLICATION_JSON).content("{\"calificacion\":3}")).andExpect(status().isConflict());
        mvc.perform(get("/api/v1/resenas/producto/3")).andExpect(status().isOk())
                .andExpect(jsonPath("$.cantidad").value(1)).andExpect(jsonPath("$.promedio").value(4.0));
    }

    @Test
    void favoritosSonPorUsuario() throws Exception {
        mvc.perform(get("/api/v1/favoritos")).andExpect(status().isUnauthorized());
        String vendedor = bearer("vendedor@duoc.cl", "vende123");
        mvc.perform(post("/api/v1/favoritos/2").header("Authorization", vendedor)).andExpect(status().isCreated());
        mvc.perform(post("/api/v1/favoritos/2").header("Authorization", vendedor)).andExpect(status().isCreated());
        mvc.perform(get("/api/v1/favoritos").header("Authorization", vendedor)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].codigo").value("PZ-002"));
        mvc.perform(delete("/api/v1/favoritos/2").header("Authorization", vendedor)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/v1/favoritos/2").header("Authorization", vendedor)).andExpect(status().isNotFound());
    }

    @Test
    void cuponCalculaDescuentoYRespetaMinimo() throws Exception {
        mvc.perform(get("/api/v1/cupones/validar").param("codigo", "duoc10").param("subtotal", "30000"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.descuento").value(3000))
                .andExpect(jsonPath("$.totalConDescuento").value(27000));
        mvc.perform(get("/api/v1/cupones/validar").param("codigo", "PIXEL20").param("subtotal", "10000"))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/v1/cupones/validar").param("codigo", "NOEXISTE").param("subtotal", "10000"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/cupones").header("Authorization", bearer("vendedor@duoc.cl", "vende123")))
                .andExpect(status().isForbidden());
    }

    @Test
    void carritoValidaStockYCalculaEnvio() throws Exception {
        String admin = bearer("admin@duoc.cl", "admin123");
        mvc.perform(delete("/api/v1/carrito").header("Authorization", admin)).andExpect(status().isNoContent());
        // Circuito Turbo (6) no tiene stock; Arena Libre (7) es gratis: solo 1 unidad
        mvc.perform(put("/api/v1/carrito/items/6").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"cantidad\":1}")).andExpect(status().isConflict());
        mvc.perform(put("/api/v1/carrito/items/7").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"cantidad\":2}")).andExpect(status().isConflict());
        mvc.perform(put("/api/v1/carrito/items/1").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cantidad\":2}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.subtotal").value(59980))
                .andExpect(jsonPath("$.costoDespacho").value(0));
        mvc.perform(put("/api/v1/carrito/items/1").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cantidad\":1}"))
                .andExpect(jsonPath("$.items.length()").value(1)).andExpect(jsonPath("$.costoDespacho").value(3990));
        mvc.perform(delete("/api/v1/carrito/items/1").header("Authorization", admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    void pagoDeOrdenPropiaYTarjetaRechazada() throws Exception {
        String cliente = bearer("cliente@gmail.com", "cliente1");
        String orden = mvc.perform(post("/api/v1/ordenes").header("Authorization", cliente).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"direccionEnvio\":\"Los Carrera 555\",\"comunaId\":9001,\"items\":[{\"productoId\":5,\"cantidad\":1}]}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = json.readTree(orden).get("id").asLong();
        mvc.perform(post("/api/v1/pagos").header("Authorization", cliente).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ordenId\":" + id + ",\"medio\":\"TARJETA_CREDITO\",\"numeroTarjeta\":\"4111 1111 1111 0000\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.estado").value("RECHAZADO"));
        mvc.perform(post("/api/v1/pagos").header("Authorization", cliente).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ordenId\":" + id + ",\"medio\":\"TARJETA_DEBITO\",\"numeroTarjeta\":\"4111111111111111\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.estado").value("APROBADO"))
                .andExpect(jsonPath("$.ultimosDigitos").value("1111"));
        mvc.perform(post("/api/v1/pagos").header("Authorization", cliente).contentType(MediaType.APPLICATION_JSON)
                .content("{\"ordenId\":" + id + ",\"medio\":\"TRANSFERENCIA\"}")).andExpect(status().isConflict());
        mvc.perform(get("/api/v1/pagos/orden/" + id).header("Authorization", cliente)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/v1/pagos").header("Authorization", cliente)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/pagos").header("Authorization", bearer("vendedor@duoc.cl", "vende123"))).andExpect(status().isOk());
    }

    @Test
    void despachoCotizaYEntregaSeguimiento() throws Exception {
        mvc.perform(get("/api/v1/despachos/cotizar").param("subtotal", "20000"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.costoEnvio").value(3990))
                .andExpect(jsonPath("$.faltaParaEnvioGratis").value(30000));
        mvc.perform(get("/api/v1/despachos/cotizar").param("subtotal", "20000").param("metodo", "RETIRO_TIENDA"))
                .andExpect(jsonPath("$.costoEnvio").value(0));
        String admin = bearer("admin@duoc.cl", "admin123");
        mvc.perform(put("/api/v1/despachos/orden/1").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"empresa\":\"Chilexpress\",\"codigoSeguimiento\":\"cx123\"}")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/despachos/orden/1").header("Authorization", bearer("cliente@gmail.com", "cliente1")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.codigoSeguimiento").value("CX123"))
                .andExpect(jsonPath("$.etapas[1].completada").value(true));
        mvc.perform(put("/api/v1/despachos/orden/1").header("Authorization", bearer("vendedor@duoc.cl", "vende123"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"empresa\":\"X\",\"codigoSeguimiento\":\"Y\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void reportesParaAdminYVendedor() throws Exception {
        String vendedor = bearer("vendedor@duoc.cl", "vende123");
        mvc.perform(get("/api/v1/reportes/resumen").header("Authorization", vendedor)).andExpect(status().isOk())
                .andExpect(jsonPath("$.productos").value(8)).andExpect(jsonPath("$.usuariosPorRol.ADMINISTRADOR").value(greaterThanOrEqualTo(1)));
        mvc.perform(get("/api/v1/reportes/top-productos").header("Authorization", vendedor)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(greaterThanOrEqualTo(1)));
        mvc.perform(get("/api/v1/reportes/ventas-por-categoria").header("Authorization", vendedor)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/reportes/resumen").header("Authorization", bearer("cliente@gmail.com", "cliente1")))
                .andExpect(status().isForbidden());
    }

    @Test
    void inventarioRegistraMovimientosConKardex() throws Exception {
        String admin = bearer("admin@duoc.cl", "admin123");
        // Ciudad en Pausa (8) parte con 9 unidades
        mvc.perform(post("/api/v1/inventario/movimientos").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productoId\":8,\"tipo\":\"ENTRADA\",\"cantidad\":5,\"motivo\":\"Compra a proveedor\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.stockNuevo").value(14));
        mvc.perform(post("/api/v1/inventario/movimientos").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"productoId\":8,\"tipo\":\"SALIDA\",\"cantidad\":100,\"motivo\":\"Merma\"}")).andExpect(status().isConflict());
        mvc.perform(post("/api/v1/inventario/movimientos").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productoId\":8,\"tipo\":\"AJUSTE\",\"cantidad\":9,\"motivo\":\"Conteo físico\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.stockAnterior").value(14));
        String vendedor = bearer("vendedor@duoc.cl", "vende123");
        mvc.perform(get("/api/v1/inventario/movimientos").param("productoId", "8").header("Authorization", vendedor))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(post("/api/v1/inventario/movimientos").header("Authorization", vendedor).contentType(MediaType.APPLICATION_JSON)
                .content("{\"productoId\":8,\"tipo\":\"ENTRADA\",\"cantidad\":1,\"motivo\":\"x\"}")).andExpect(status().isForbidden());
    }
}

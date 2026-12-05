package cl.duoc.pixelzone;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegracionTest {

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

    @Test
    void catalogoEsPublico() throws Exception {
        mvc.perform(get("/api/v1/productos")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(8));
    }

    @Test
    void loginConCredencialesIncorrectasDevuelve401() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"correo\":\"admin@duoc.cl\",\"password\":\"malaclave\"}")).andExpect(status().isUnauthorized());
    }

    @Test
    void crearProductoSinTokenDevuelve401() throws Exception {
        mvc.perform(post("/api/v1/productos").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void vendedorPuedeVerOrdenesPeroNoUsuarios() throws Exception {
        String t = token("vendedor@duoc.cl", "vende123");
        mvc.perform(get("/api/v1/ordenes").header("Authorization", "Bearer " + t)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/usuarios").header("Authorization", "Bearer " + t)).andExpect(status().isForbidden());
    }

    @Test
    void productoInvalidoDevuelveErroresPorCampo() throws Exception {
        String t = token("admin@duoc.cl", "admin123");
        mvc.perform(post("/api/v1/productos").header("Authorization", "Bearer " + t).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"AB\",\"nombre\":\"\",\"precio\":-1,\"stock\":1,\"categoriaId\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.codigo").exists())
                .andExpect(jsonPath("$.errores.precio").exists());
    }

    @Test
    void compraSinStockEsRechazada() throws Exception {
        String t = token("cliente@gmail.com", "cliente1");
        mvc.perform(post("/api/v1/ordenes").header("Authorization", "Bearer " + t).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productoId\":6,\"cantidad\":1}],\"direccionEnvio\":\"Calle 1\",\"comunaId\":1001}"))
                .andExpect(status().isConflict());
    }

    @Test
    void vendedorSoloVisualizaOrdenesYProductos() throws Exception {
        String t = token("vendedor@duoc.cl", "vende123");
        mvc.perform(get("/api/v1/ordenes/1").header("Authorization", "Bearer " + t)).andExpect(status().isOk());
        mvc.perform(put("/api/v1/ordenes/1/estado").param("estado", "ENVIADA").header("Authorization", "Bearer " + t))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/productos/1").header("Authorization", "Bearer " + t)).andExpect(status().isForbidden());
    }

    @Test
    void contactoEsPublicoYSoloElAdminLeeLosMensajes() throws Exception {
        mvc.perform(post("/api/v1/mensajes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"correo\":\"ana@gmail.com\",\"comentario\":\"Hola\"}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/mensajes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"correo\":\"ana@hotmail.com\",\"comentario\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.correo").exists())
                .andExpect(jsonPath("$.errores.comentario").exists());
        String cliente = token("cliente@gmail.com", "cliente1");
        mvc.perform(get("/api/v1/mensajes").header("Authorization", "Bearer " + cliente)).andExpect(status().isForbidden());
        String admin = token("admin@duoc.cl", "admin123");
        mvc.perform(get("/api/v1/mensajes").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].nombre").value("Ana"));
    }

    @Test
    void noSeEliminaUnProductoConOrdenes() throws Exception {
        String t = token("admin@duoc.cl", "admin123");
        String orden = mvc.perform(get("/api/v1/ordenes/1").header("Authorization", "Bearer " + t))
                .andReturn().getResponse().getContentAsString();
        long productoId = json.readTree(orden).get("detalles").get(0).get("productoId").asLong();
        mvc.perform(delete("/api/v1/productos/" + productoId).header("Authorization", "Bearer " + t)).andExpect(status().isConflict());
    }

    @Test
    void vendedorNoPuedeComprar() throws Exception {
        String t = token("vendedor@duoc.cl", "vende123");
        mvc.perform(post("/api/v1/ordenes").header("Authorization", "Bearer " + t).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productoId\":1,\"cantidad\":1}],\"direccionEnvio\":\"Calle 1\",\"comunaId\":1001}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void clienteSoloVeSusOrdenes() throws Exception {
        String t = token("cliente@gmail.com", "cliente1");
        mvc.perform(get("/api/v1/ordenes/mias").header("Authorization", "Bearer " + t)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/ordenes").header("Authorization", "Bearer " + t)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/ordenes/1").header("Authorization", "Bearer " + t)).andExpect(status().isForbidden());
    }

    @Test
    void ordenesSinTokenDevuelve401() throws Exception {
        mvc.perform(get("/api/v1/ordenes/mias")).andExpect(status().isUnauthorized());
    }

    @Test
    void perfilRequiereTokenYSePuedeEditar() throws Exception {
        mvc.perform(get("/api/v1/auth/perfil")).andExpect(status().isUnauthorized());
        String t = token("cliente@gmail.com", "cliente1");
        String perfil = mvc.perform(get("/api/v1/auth/perfil").header("Authorization", "Bearer " + t))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long comunaId = json.readTree(perfil).get("comunaId").asLong();
        mvc.perform(put("/api/v1/auth/perfil").header("Authorization", "Bearer " + t).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Camila\",\"apellidos\":\"Rojas Díaz\",\"comunaId\":" + comunaId
                                + ",\"direccion\":\"Av. Nueva 123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.direccion").value("Av. Nueva 123"))
                .andExpect(jsonPath("$.correo").value("cliente@gmail.com"));
    }

    @Test
    void cambioDePasswordExigeLaActual() throws Exception {
        String t = token("vendedor@duoc.cl", "vende123");
        mvc.perform(put("/api/v1/auth/password").header("Authorization", "Bearer " + t).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"actual\":\"incorrecta\",\"nueva\":\"nueva123\"}"))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/v1/auth/password").header("Authorization", "Bearer " + t).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"actual\":\"vende123\",\"nueva\":\"x\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void clienteNoPuedeCancelarOrdenesAjenas() throws Exception {
        String admin = token("admin@duoc.cl", "admin123");
        String orden = mvc.perform(post("/api/v1/ordenes").header("Authorization", "Bearer " + admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productoId\":1,\"cantidad\":1}],\"direccionEnvio\":\"Calle 1\",\"comunaId\":1001,\"metodoEntrega\":\"RETIRO_TIENDA\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.costoEnvio").value(0))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(orden).get("id").asLong();
        String cliente = token("cliente@gmail.com", "cliente1");
        mvc.perform(put("/api/v1/ordenes/" + id + "/cancelar").header("Authorization", "Bearer " + cliente))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/v1/ordenes/" + id + "/cancelar").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("CANCELADA"));
    }
}

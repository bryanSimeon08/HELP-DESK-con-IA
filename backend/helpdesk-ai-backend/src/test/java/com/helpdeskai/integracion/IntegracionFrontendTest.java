package com.helpdeskai.integracion;

import com.helpdeskai.categorias.Categoria;
import com.helpdeskai.categorias.CategoriaRepository;
import com.helpdeskai.security.JwtService;
import com.helpdeskai.usuarios.RolUsuario;
import com.helpdeskai.usuarios.Usuario;
import com.helpdeskai.usuarios.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Semana 16 · Comunicación entre frontend y backend. Lo que Angular (http://localhost:4200)
 * necesita de la API para que la integración funcione y los errores sean controlados:
 * CORS con preflight, DTOs en vez de entidades, un único formato de error y códigos HTTP correctos.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:integracion;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class IntegracionFrontendTest {

    private static final String ANGULAR = "http://localhost:4200";

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private CategoriaRepository categoriaRepository;

    private String tokenAdmin;

    @BeforeEach
    void usuario() {
        String email = "admin-integracion@smarthelp.com";
        if (!usuarioRepository.existsByEmail(email)) {
            usuarioRepository.save(Usuario.builder().nombre("Admin").email(email).passwordHash("x")
                    .rol(RolUsuario.ADMIN).activo(true).build());
        }
        tokenAdmin = jwtService.generarToken(User.withUsername(email).password("x").roles("ADMIN").build());
    }

    // ---------- CORS ----------

    @Test
    void preflightDesdeAngularSeAutorizaAunqueNoLleveToken() throws Exception {
        // El navegador pregunta "¿me permites?" con OPTIONS y SIN token antes de enviar la petición real.
        mockMvc.perform(options("/api/tickets")
                        .header(HttpHeaders.ORIGIN, ANGULAR)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ANGULAR))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, containsString("GET")))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS, containsStringIgnoringCase("authorization")));
    }

    @Test
    void preflightDesdeUnOrigenNoAutorizadoSeRechaza() throws Exception {
        mockMvc.perform(options("/api/tickets")
                        .header(HttpHeaders.ORIGIN, "https://sitio-desconocido.com")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void laRespuestaRealTambienLlevaLaCabeceraCors() throws Exception {
        mockMvc.perform(get("/api/categorias").header(HttpHeaders.ORIGIN, ANGULAR))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ANGULAR));
    }

    // ---------- Contrato: DTO, no entidad ----------

    @Test
    void lasCategoriasSalenComoDtoConLosMismosNombresQueEnAngular() throws Exception {
        Categoria categoria = categoriaRepository.save(Categoria.builder().nombre("Redes " + System.nanoTime()).build());

        mockMvc.perform(get("/api/categorias/{id}", categoria.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(categoria.getId()))
                .andExpect(jsonPath("$.nombre").value(categoria.getNombre()))
                .andExpect(jsonPath("$.length()").value(2));
    }

    // ---------- Errores controlados: un solo formato y el código correcto ----------

    @Test
    void unRecursoQueNoExisteResponde404ConMensajeParaElUsuario() throws Exception {
        mockMvc.perform(get("/api/categorias/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.mensaje").isNotEmpty())
                .andExpect(jsonPath("$.ruta").value("/api/categorias/999999"))
                .andExpect(content().string(not(containsString("Exception"))));
    }

    @Test
    void unaRutaMalEscritaResponde404() throws Exception {
        // /api/categoria (sin "s"): el endpoint no existe.
        mockMvc.perform(get("/api/categoria").header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje", containsString("no existe")));
    }

    @Test
    void enviarTextoEnVezDeJsonResponde415() throws Exception {
        // Lo que pasa en Angular con http.post(url, JSON.stringify(obj)): viaja como text/plain.
        mockMvc.perform(post("/api/categorias")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("{\"nombre\":\"Hardware\"}"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415))
                .andExpect(jsonPath("$.mensaje", containsString("application/json")));
    }

    @Test
    void unMetodoNoPermitidoResponde405() throws Exception {
        mockMvc.perform(delete("/api/auth/login"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.mensaje", containsString("DELETE")));
    }

    @Test
    void losErroresDeSeguridadTienenElMismoFormatoQueLosDemas() throws Exception {
        mockMvc.perform(get("/api/tickets").header(HttpHeaders.ORIGIN, ANGULAR))
                .andExpect(status().isUnauthorized())
                // Con la cabecera CORS, Angular puede leer el 401 (si faltara, vería status 0).
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ANGULAR))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.mensaje").isNotEmpty())
                .andExpect(jsonPath("$.ruta").value("/api/tickets"))
                .andExpect(jsonPath("$.timestamp").isString());
    }

    // ---------- Contrato documentado ----------

    @Test
    void swaggerDocumentaElContratoDeLaApi() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/categorias']").exists())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
    }
}

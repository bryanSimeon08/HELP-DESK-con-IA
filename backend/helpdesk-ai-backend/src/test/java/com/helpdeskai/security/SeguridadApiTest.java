package com.helpdeskai.security;

import com.helpdeskai.usuarios.RolUsuario;
import com.helpdeskai.usuarios.Usuario;
import com.helpdeskai.usuarios.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Prueba la cadena de seguridad completa (filtro JWT + reglas + @PreAuthorize)
 * sobre una base H2 en memoria. Casos equivalentes a la tabla de Postman de la Semana 9.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:seguridad;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class SeguridadApiTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Value("${app.jwt.secret}")
    private String secreto;

    private String tokenAdmin;
    private String tokenTecnico;

    @BeforeEach
    void usuarios() {
        tokenAdmin = crearUsuarioYToken("admin@smarthelp.com", RolUsuario.ADMIN);
        tokenTecnico = crearUsuarioYToken("tecnico@smarthelp.com", RolUsuario.TECNICO);
    }

    private String crearUsuarioYToken(String email, RolUsuario rol) {
        if (!usuarioRepository.existsByEmail(email)) {
            usuarioRepository.save(Usuario.builder()
                    .nombre(email).email(email).passwordHash(passwordEncoder.encode("clave12345"))
                    .rol(rol).activo(true).build());
        }
        return jwtService.generarToken(User.withUsername(email).password("x").roles(rol.name()).build());
    }

    @Test
    void sinTokenResponde401EnJson() throws Exception {
        mockMvc.perform(get("/api/tickets"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void tokenAlteradoResponde401() throws Exception {
        // Un técnico edita el payload para hacerse pasar por ADMIN pero conserva la firma original:
        // la firma ya no coincide (SignatureException) y el token se rechaza.
        String[] partes = tokenTecnico.split("\\.");
        String payloadFalso = Base64.getUrlEncoder().withoutPadding().encodeToString(
                ("{\"sub\":\"admin@smarthelp.com\",\"rol\":\"ADMIN\",\"exp\":" + (System.currentTimeMillis() / 1000 + 3600) + "}")
                        .getBytes(StandardCharsets.UTF_8));
        String alterado = partes[0] + "." + payloadFalso + "." + partes[2];

        mockMvc.perform(get("/api/dashboard/resumen").header("Authorization", "Bearer " + alterado))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenVencidoResponde401() throws Exception {
        String vencido = new JwtService(secreto, -1000, -1000)
                .generarToken(User.withUsername("tecnico@smarthelp.com").password("x").roles("TECNICO").build());

        mockMvc.perform(get("/api/tickets").header("Authorization", "Bearer " + vencido))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenInvalidoNoBloqueaRutasPublicas() throws Exception {
        mockMvc.perform(get("/api/categorias").header("Authorization", "Bearer basura"))
                .andExpect(status().isOk());
    }

    @Test
    void tecnicoAutenticadoPuedeVerLaBandeja() throws Exception {
        mockMvc.perform(get("/api/tickets").header("Authorization", "Bearer " + tokenTecnico))
                .andExpect(status().isOk());
    }

    @Test
    void tecnicoNoPuedeCrearCategorias403() throws Exception {
        mockMvc.perform(post("/api/categorias")
                        .header("Authorization", "Bearer " + tokenTecnico)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Software\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void tecnicoNoPuedeVerElDashboard403() throws Exception {
        mockMvc.perform(get("/api/dashboard/resumen").header("Authorization", "Bearer " + tokenTecnico))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminPuedeCrearCategoriasYVerElDashboard() throws Exception {
        mockMvc.perform(post("/api/categorias")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Software " + System.nanoTime() + "\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/dashboard/resumen").header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTickets").isNumber());
    }

    @Test
    void loginConClaveIncorrectaResponde401() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@smarthelp.com\",\"password\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginCorrectoDevuelveTokenTipoRolYExpiracion() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@smarthelp.com\",\"password\":\"clave12345\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isString())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.rol").value("ADMIN"))
                .andExpect(jsonPath("$.expiraEnSegundos").value(900))
                .andExpect(jsonPath("$.refreshToken").isString());
    }

    @Test
    void loginConCamposVaciosResponde400() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.email").exists())
                .andExpect(jsonPath("$.errores.password").exists());
    }

    @Test
    void refreshTokenEntregaUnAccessTokenNuevo() throws Exception {
        // Un refresh token real: el que entrega el login (pertenece a una sesión guardada en la base).
        String login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"tecnico@smarthelp.com\",\"password\":\"clave12345\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String refresh = JsonPath.read(login, "$.refreshToken");

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isString())
                .andExpect(jsonPath("$.rol").value("TECNICO"));
    }

    @Test
    void refreshTokenNoSirveComoAccessToken() throws Exception {
        String refresh = jwtService.generarRefreshToken(
                User.withUsername("tecnico@smarthelp.com").password("x").roles("TECNICO").build(), UUID.randomUUID());

        mockMvc.perform(get("/api/tickets").header("Authorization", "Bearer " + refresh))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void accessTokenNoSirveParaRefrescar() throws Exception {
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + tokenTecnico + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tecnicoNoPuedeAdministrarUsuarios403() throws Exception {
        mockMvc.perform(get("/api/usuarios").header("Authorization", "Bearer " + tokenTecnico))
                .andExpect(status().isForbidden());
    }
}

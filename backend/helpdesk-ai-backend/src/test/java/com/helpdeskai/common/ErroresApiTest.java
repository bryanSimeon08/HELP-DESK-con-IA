package com.helpdeskai.common;

import com.helpdeskai.security.JwtService;
import com.helpdeskai.usuarios.RolUsuario;
import com.helpdeskai.usuarios.Usuario;
import com.helpdeskai.usuarios.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Formato de los errores de la API (semana 13): cada error trae status, error, mensaje y ruta,
 * y los de validación o duplicado traen el mensaje asociado a su campo en "errores".
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:errores;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class ErroresApiTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private UsuarioRepository usuarioRepository;

    private String tokenAdmin;
    private String tokenTecnico;

    @BeforeEach
    void usuarios() {
        tokenAdmin = token("admin-errores@smarthelp.com", RolUsuario.ADMIN);
        tokenTecnico = token("tecnico-errores@smarthelp.com", RolUsuario.TECNICO);
    }

    private String token(String email, RolUsuario rol) {
        if (!usuarioRepository.existsByEmail(email)) {
            usuarioRepository.save(Usuario.builder().nombre("Usuario " + rol).email(email).passwordHash("x")
                    .rol(rol).activo(true).build());
        }
        return jwtService.generarToken(User.withUsername(email).password("x").roles(rol.name()).build());
    }

    @Test
    void unaCategoriaRepetidaResponde409ConElErrorEnSuCampo() throws Exception {
        String json = "{\"nombre\":\"Impresoras " + System.nanoTime() + "\"}";
        mockMvc.perform(post("/api/categorias").header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/categorias").header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.ruta").value("/api/categorias"))
                .andExpect(jsonPath("$.errores.nombre").value("Ya existe una categoría con ese nombre."));
    }

    @Test
    void contrasenasDistintasSeRechazanConValidacionCruzada() throws Exception {
        mockMvc.perform(post("/api/usuarios").header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Ana Torres","email":"ana.torres@smarthelp.com",
                                 "password":"Clave1234","confirmarPassword":"Clave9999","rol":"TECNICO"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Hay campos con datos inválidos"))
                .andExpect(jsonPath("$.errores.passwordsCoinciden").value("Las contraseñas no coinciden"));
    }

    @Test
    void celularConFormatoIncorrectoResponde400EnSuCampo() throws Exception {
        mockMvc.perform(post("/api/tickets").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombreSolicitante":"Ana","emailSolicitante":"ana@example.com",
                                 "telefonoSolicitante":"812345678","titulo":"Sin red","descripcion":"No hay internet"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.telefonoSolicitante").value("El celular debe tener 9 dígitos y empezar con 9"));
    }

    @Test
    void unJsonMalEscritoResponde400SinTrazaDeJava() throws Exception {
        mockMvc.perform(post("/api/tickets").contentType(MediaType.APPLICATION_JSON).content("{\"titulo\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.mensaje").value("El cuerpo de la petición no es un JSON válido o tiene valores no permitidos."))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    void unIdQueNoEsNumeroResponde400() throws Exception {
        mockMvc.perform(get("/api/tickets/abc").header("Authorization", "Bearer " + tokenTecnico))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El valor de 'id' no es válido."));
    }

    @Test
    void perfilSinTokenResponde401YConTokenDevuelveLosDatosDelUsuario() throws Exception {
        mockMvc.perform(get("/api/perfil")).andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/perfil").header("Authorization", "Bearer " + tokenTecnico))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("tecnico-errores@smarthelp.com"))
                .andExpect(jsonPath("$.rol").value("TECNICO"));
    }
}

package com.helpdeskai.adjuntos;

import com.helpdeskai.security.JwtService;
import com.helpdeskai.tickets.Ticket;
import com.helpdeskai.tickets.TicketRepository;
import com.helpdeskai.usuarios.RolUsuario;
import com.helpdeskai.usuarios.Usuario;
import com.helpdeskai.usuarios.UsuarioRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Subida de adjuntos al disco y descarga pública por /archivos/** (con la seguridad real). */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:adjuntos;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class AdjuntosApiTest {

    private static final String BACKEND = "http://localhost:8080";

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private TicketRepository ticketRepository;

    private String token;
    private Ticket ticket;

    @BeforeEach
    void datos() {
        String email = "tecnico-adjuntos@smarthelp.com";
        if (!usuarioRepository.existsByEmail(email)) {
            usuarioRepository.save(Usuario.builder().nombre("Técnico").email(email).passwordHash("x")
                    .rol(RolUsuario.TECNICO).activo(true).build());
        }
        token = jwtService.generarToken(User.withUsername(email).password("x").roles("TECNICO").build());
        ticket = ticketRepository.save(Ticket.builder().titulo("Pantalla rota").descripcion("Adjunto foto").build());
    }

    @Test
    void elPersonalSubeUnaImagenYSeDescargaPorSuUrlSinToken() throws Exception {
        MockMultipartFile png = new MockMultipartFile("archivo", "C:\\fakepath\\captura de pantalla.png", "image/png",
                AlmacenamientoArchivosServiceTest.PNG);

        String json = mockMvc.perform(multipart("/api/tickets/{id}/adjuntos", ticket.getId())
                        .file(png).header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombreArchivo").value("captura de pantalla.png"))
                .andExpect(jsonPath("$.url", matchesPattern(
                        BACKEND + "/archivos/tickets/" + ticket.getId() + "/[0-9a-f-]{36}\\.png")))
                .andReturn().getResponse().getContentAsString();

        String ruta = JsonPath.<String>read(json, "$.url").substring(BACKEND.length());
        mockMvc.perform(get(ruta))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes(AlmacenamientoArchivosServiceTest.PNG));
    }

    @Test
    void rechazaHtmlDisfrazadoDeImagen() throws Exception {
        MockMultipartFile falso = new MockMultipartFile("archivo", "pagina.html", "image/png",
                "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/tickets/{id}/adjuntos", ticket.getId())
                        .file(falso).header("Authorization", "Bearer " + token))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void unArchivoQueNoExisteDa404() throws Exception {
        mockMvc.perform(get("/archivos/tickets/1/00000000-0000-0000-0000-000000000000.png"))
                .andExpect(status().isNotFound());
    }
}

package com.helpdeskai.privacidad;

import com.helpdeskai.ia.GeminiClient;
import com.helpdeskai.solicitantes.Solicitante;
import com.helpdeskai.solicitantes.SolicitanteRepository;
import com.helpdeskai.tickets.EstadoTicket;
import com.helpdeskai.tickets.Ticket;
import com.helpdeskai.tickets.TicketRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Comparator;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Ley 29733: consentimiento informado en el formulario público y fin del plazo de conservación. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:privacidad;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.privacidad.responsable=Empresa de Prueba S.A.C.",
        "app.privacidad.meses-retencion=12"
})
@AutoConfigureMockMvc
class PrivacidadApiTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private SolicitanteRepository solicitanteRepository;
    @Autowired private TicketRepository ticketRepository;
    @Autowired private AnonimizacionSolicitantes anonimizacion;
    @Autowired private JdbcTemplate jdbc;
    @MockitoBean private GeminiClient gemini; // crear un ticket dispara el análisis de IA

    private static String ticket(String aceptaPrivacidad) {
        String campo = aceptaPrivacidad == null ? "" : ",\"aceptaPrivacidad\":" + aceptaPrivacidad;
        return "{\"nombreSolicitante\":\"Ana Torres\",\"emailSolicitante\":\"ana@correo.com\","
                + "\"titulo\":\"No hay internet\",\"descripcion\":\"Sin conexión en el aula 201 desde la mañana\"" + campo + "}";
    }

    @Test
    void sinAceptarLaPoliticaNoSeCreaElTicket() throws Exception {
        mockMvc.perform(post("/api/tickets").contentType(MediaType.APPLICATION_JSON).content(ticket(null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.aceptaPrivacidad").value("Debes aceptar la política de privacidad para enviar el ticket"));
        mockMvc.perform(post("/api/tickets").contentType(MediaType.APPLICATION_JSON).content(ticket("false")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.aceptaPrivacidad").exists());
    }

    @Test
    void alAceptarSeGuardaCuandoYQueVersionAcepto() throws Exception {
        mockMvc.perform(post("/api/tickets").contentType(MediaType.APPLICATION_JSON).content(ticket("true")))
                .andExpect(status().isCreated());

        Solicitante ultimo = solicitanteRepository.findAll().stream()
                .max(Comparator.comparing(Solicitante::getId)).orElseThrow();
        assertNotNull(ultimo.getFechaConsentimiento());
        assertEquals("1.0", ultimo.getVersionPolitica());
    }

    @Test
    void laPoliticaEsPublicaYMuestraLosDatosConfigurados() throws Exception {
        mockMvc.perform(get("/api/privacidad"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value("1.0"))
                .andExpect(jsonPath("$.responsable").value("Empresa de Prueba S.A.C."))
                .andExpect(jsonPath("$.ruc").value(""))
                .andExpect(jsonPath("$.mesesRetencion").value(12));
    }

    @Test
    void seAnonimizanSoloLosSolicitantesConTicketsCerradosHaceMasDelPlazo() {
        Solicitante viejo = solicitanteConTicket(EstadoTicket.CERRADO, 13);
        Solicitante reciente = solicitanteConTicket(EstadoTicket.CERRADO, 2);
        Solicitante abierto = solicitanteConTicket(EstadoTicket.EN_PROGRESO, 20);

        assertTrue(anonimizacion.anonimizarVencidos() >= 1);

        Solicitante anonimo = solicitanteRepository.findById(viejo.getId()).orElseThrow();
        assertEquals("Solicitante anonimizado", anonimo.getNombre());
        assertEquals("anonimo-" + viejo.getId() + "@anonimizado.invalid", anonimo.getEmail());
        assertNull(anonimo.getTelefono());
        assertNotNull(anonimo.getFechaAnonimizacion());

        assertEquals("Ana Torres", solicitanteRepository.findById(reciente.getId()).orElseThrow().getNombre());
        assertEquals("Ana Torres", solicitanteRepository.findById(abierto.getId()).orElseThrow().getNombre());
    }

    private Solicitante solicitanteConTicket(EstadoTicket estado, int mesesDesdeLaUltimaActividad) {
        Solicitante solicitante = solicitanteRepository.save(Solicitante.builder()
                .nombre("Ana Torres").email("ana@correo.com").telefono("987654321").build());
        Ticket ticket = ticketRepository.save(Ticket.builder().titulo("Impresora").descripcion("No imprime")
                .creadoPorSolicitante(solicitante).build());
        jdbc.update("update tickets set estado = ?, fecha_actualizacion = dateadd('MONTH', ?, current_timestamp) where id = ?",
                estado.name(), -mesesDesdeLaUltimaActividad, ticket.getId());
        return solicitante;
    }
}

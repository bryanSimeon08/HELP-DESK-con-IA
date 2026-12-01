package com.helpdeskai.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

/** Límite de peticiones públicas por IP, con un reloj controlado (sin esperar minutos reales). */
class LimitePeticionesFilterTest {

    /** Reloj que el test puede adelantar. */
    static class RelojManual extends Clock {
        Instant ahora = Instant.parse("2026-01-01T10:00:00Z");

        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return ahora; }
    }

    private final RelojManual reloj = new RelojManual();
    // 2 tickets, 3 comentarios y 1 adjunto por IP cada 10 minutos
    private final LimitePeticionesFilter filtro = new LimitePeticionesFilter(2, 3, 1, Duration.ofMinutes(10), reloj);

    private int enviar(String metodo, String ruta, String ip) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(metodo, ruta);
        request.setRemoteAddr(ip);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filtro.doFilter(request, response, new MockFilterChain());
        return response.getStatus();
    }

    @Test
    void alPasarElLimiteResponde429ConRetryAfter() throws Exception {
        assertEquals(200, enviar("POST", "/api/tickets", "1.1.1.1"));
        assertEquals(200, enviar("POST", "/api/tickets", "1.1.1.1"));

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/tickets");
        request.setRemoteAddr("1.1.1.1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        filtro.doFilter(request, response, new MockFilterChain());

        assertEquals(429, response.getStatus());
        assertEquals("600", response.getHeader("Retry-After"));
        assertTrue(response.getContentAsString().contains("\"status\":429"));
    }

    @Test
    void elLoginYOlvideClaveTienenLimitePorIp() throws Exception {
        // Valores por defecto de este constructor: 20 logins y 5 pedidos de enlace por ventana.
        for (int i = 0; i < 20; i++) {
            assertEquals(200, enviar("POST", "/api/auth/login", "3.3.3.3"));
        }
        assertEquals(429, enviar("POST", "/api/auth/login", "3.3.3.3"));

        for (int i = 0; i < 5; i++) {
            assertEquals(200, enviar("POST", "/api/auth/olvide-clave", "3.3.3.3"));
        }
        assertEquals(429, enviar("POST", "/api/auth/olvide-clave", "3.3.3.3"));
        // Renovar el token no tiene límite: lo hace la app sola cada 15 minutos.
        assertEquals(200, enviar("POST", "/api/auth/refresh", "3.3.3.3"));
    }

    @Test
    void cadaIpTieneSuPropioContador() throws Exception {
        enviar("POST", "/api/tickets", "1.1.1.1");
        enviar("POST", "/api/tickets", "1.1.1.1");
        assertEquals(429, enviar("POST", "/api/tickets", "1.1.1.1"));
        assertEquals(200, enviar("POST", "/api/tickets", "2.2.2.2"));
    }

    @Test
    void elContadorSeReiniciaAlTerminarLaVentana() throws Exception {
        enviar("POST", "/api/tickets", "1.1.1.1");
        enviar("POST", "/api/tickets", "1.1.1.1");
        assertEquals(429, enviar("POST", "/api/tickets", "1.1.1.1"));

        reloj.ahora = reloj.ahora.plus(Duration.ofMinutes(10));
        assertEquals(200, enviar("POST", "/api/tickets", "1.1.1.1"));
    }

    @Test
    void chatYAdjuntosPublicosTienenSuPropioLimite() throws Exception {
        String chat = "/api/tickets/seguimiento/6f1c2d3e-0000-4000-8000-000000000001/comentarios";
        for (int i = 0; i < 3; i++) {
            assertEquals(200, enviar("POST", chat, "1.1.1.1"));
        }
        assertEquals(429, enviar("POST", chat, "1.1.1.1"));

        String adjuntos = "/api/tickets/seguimiento/6f1c2d3e-0000-4000-8000-000000000001/adjuntos";
        assertEquals(200, enviar("POST", adjuntos, "1.1.1.1"));
        assertEquals(429, enviar("POST", adjuntos, "1.1.1.1"));
    }

    @Test
    void noLimitaLecturasNiRutasDelPersonal() throws Exception {
        for (int i = 0; i < 10; i++) {
            assertEquals(200, enviar("GET", "/api/tickets/seguimiento/abc/comentarios", "1.1.1.1"));
            assertEquals(200, enviar("POST", "/api/tickets/5/comentarios", "1.1.1.1"));
        }
    }
}

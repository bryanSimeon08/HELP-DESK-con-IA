package com.helpdeskai.email;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** El HTML de los correos nunca debe incluir etiquetas escritas por el solicitante o el técnico. */
class EmailServiceTest {

    private static final String ENLACE = "http://localhost:4200/seguimiento?codigo=abc";
    private static final String ATAQUE = "<a href=\"https://phishing.example\">Ingresa tu clave aquí</a><script>alert(1)</script>";

    @Test
    void elCorreoDeSeguimientoEscapaNombreYTitulo() {
        String html = EmailService.htmlCodigoSeguimiento(ATAQUE, ATAQUE, "abc", ENLACE);

        assertFalse(html.contains("<script>"));
        assertFalse(html.contains("href=\"https://phishing.example\""));
        assertTrue(html.contains("&lt;script&gt;"), "el texto se muestra tal cual, pero como texto");
    }

    @Test
    void elCorreoDeCambioDeEstadoEscapaLaSolucionYConservaSaltosDeLinea() {
        String html = EmailService.htmlCambioEstado("Ana", "Sin internet", "RESUELTO",
                "Paso 1: reiniciar\n" + ATAQUE, ENLACE);

        assertFalse(html.contains("<script>"));
        assertFalse(html.contains("href=\"https://phishing.example\""));
        assertTrue(html.contains("Paso 1: reiniciar<br>"));
    }

    @Test
    void conservaLasTildesSinConvertirlasEnEntidades() {
        String html = EmailService.htmlCodigoSeguimiento("José Muñoz", "Impresora", "abc", ENLACE);
        assertTrue(html.contains("José Muñoz"));
    }
}

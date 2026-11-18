package com.helpdeskai.ia;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Cliente de Gemini contra una API simulada (sin red y sin esperar entre reintentos). */
class GeminiClientTest {

    private static final String URL = "http://gemini.test/models/modelo-prueba:generateContent";

    private final RestClient.Builder builder = RestClient.builder().baseUrl("http://gemini.test");
    private final MockRestServiceServer api = MockRestServiceServer.bindTo(builder).build();
    private final GeminiClient cliente = new GeminiClient(builder, "clave-de-prueba", "modelo-prueba", 0);

    private static String respuestaConTexto(String texto) {
        return "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"" + texto + "\"}]}}]}";
    }

    @Test
    void laApiKeyViajaEnCabeceraYNoEnLaUrl() {
        // requestTo exige la URL exacta: sin "?key=..." (antes la clave quedaba en los logs de error)
        api.expect(requestTo(URL))
                .andExpect(header("x-goog-api-key", "clave-de-prueba"))
                .andRespond(withSuccess(respuestaConTexto("  Prueba reiniciar el router.  "), MediaType.APPLICATION_JSON));

        assertEquals("Prueba reiniciar el router.", cliente.responderChat("Sin red", "No hay internet", List.of()));
        api.verify();
    }

    @Test
    void unaRespuestaSinTextoEsUnErrorYNoUnMensajeVacio() {
        api.expect(requestTo(URL))
                .andRespond(withSuccess("{\"candidates\":[{\"finishReason\":\"SAFETY\"}]}", MediaType.APPLICATION_JSON));

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> cliente.responderChat("Sin red", "No hay internet", List.of()));
        assertTrue(error.getMessage().contains("SAFETY"));
    }

    @Test
    void reintentaCuandoGeminiEstaSaturado() {
        api.expect(times(2), requestTo(URL)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        api.expect(requestTo(URL)).andRespond(withSuccess(respuestaConTexto("Listo"), MediaType.APPLICATION_JSON));

        assertEquals("Listo", cliente.responderChat("t", "d", List.of()));
        api.verify();
    }

    @Test
    void seRindeDespuesDeTresIntentos() {
        api.expect(times(3), requestTo(URL)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertThrows(HttpServerErrorException.class, () -> cliente.responderChat("t", "d", List.of()));
        api.verify();
    }
}

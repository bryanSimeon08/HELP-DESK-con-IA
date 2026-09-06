package com.helpdeskai.ia;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.helpdeskai.ia.dto.AnalisisIaResultado;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Cliente de la API de Gemini. La IA nunca "conversa": siempre se le exige
 * una salida JSON estructurada (responseSchema), que es lo que hace que este
 * motor esté integrado al flujo de gestión del ticket y no sea un chatbot.
 */
@Component
public class GeminiClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);

    private final RestClient restClient;
    private final String apiKey;
    private final String model;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public GeminiClient(
            @Value("${app.ia.gemini-base-url}") String baseUrl,
            @Value("${app.ia.gemini-api-key}") String apiKey,
            @Value("${app.ia.gemini-model}") String model
    ) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.apiKey = apiKey;
        this.model = model;
    }

    private static final int MAX_INTENTOS = 3;

    public AnalisisIaResultado analizarTicket(String titulo, String descripcion, List<String> categoriasDisponibles) {
        String prompt = construirPrompt(titulo, descripcion, categoriasDisponibles);
        Map<String, Object> body = construirRequestBody(prompt, categoriasDisponibles);

        JsonNode respuesta = llamarConReintentos(body);
        String textoJson = extraerTexto(respuesta);

        try {
            return objectMapper.readValue(textoJson, AnalisisIaResultado.class);
        } catch (Exception e) {
            log.warn("No se pudo parsear la respuesta de Gemini: {}", textoJson, e);
            throw new IllegalStateException("Respuesta de IA no interpretable", e);
        }
    }

    /**
     * Respuesta conversacional para el chat de un ticket. Solo se usa MIENTRAS
     * el ticket no tiene técnico asignado (ver ChatIaListener) — es la
     * funcionalidad "complementaria" de chat, no el motor de clasificación.
     */
    public String responderChat(String titulo, String descripcion, List<String> historialFormateado) {
        String prompt = """
                Eres el asistente de primera línea de HelpDesk AI, un sistema de soporte
                técnico universitario. Un técnico humano todavía no ha tomado este ticket.
                Ayuda al usuario con lo que puedas (pasos para verificar el problema,
                preguntas para acotar la causa, soluciones conocidas para casos simples).
                Si el problema requiere intervención física o acceso administrativo,
                dilo claramente y explica que un técnico lo revisará pronto.
                Sé breve (máximo 3-4 líneas) y concreto. No inventes políticas de la
                institución que no conoces.

                Ticket: %s
                Descripción original: %s

                Conversación hasta ahora:
                %s

                Responde solo con tu mensaje para el usuario, sin JSON ni formato extra.
                """.formatted(titulo, descripcion, String.join("\n", historialFormateado));

        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt))))
        );

        JsonNode respuesta = llamarConReintentos(body);
        return extraerTexto(respuesta).trim();
    }

    private String extraerTexto(JsonNode respuesta) {
        return respuesta
                .path("candidates").path(0)
                .path("content").path("parts").path(0)
                .path("text").asText();
    }

    // Gemini responde 503 "high demand" con cierta frecuencia; es transitorio,
    // así que reintentamos con un pequeño backoff antes de dar el análisis por fallido.
    private JsonNode llamarConReintentos(Map<String, Object> body) {
        RuntimeException ultimoError = null;

        for (int intento = 1; intento <= MAX_INTENTOS; intento++) {
            try {
                return restClient.post()
                        .uri("/models/{model}:generateContent?key={apiKey}", model, apiKey)
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(JsonNode.class);
            } catch (org.springframework.web.client.HttpServerErrorException e) {
                ultimoError = e;
                log.warn("Gemini devolvió {} (intento {}/{})", e.getStatusCode(), intento, MAX_INTENTOS);
                esperar(intento * 1500L);
            }
        }
        throw ultimoError;
    }

    private void esperar(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private String construirPrompt(String titulo, String descripcion, List<String> categorias) {
        return """
                Eres el motor de clasificación de HelpDesk AI, un sistema de gestión de
                incidencias de soporte técnico universitario. NO eres un chatbot: tu única
                función es analizar el siguiente ticket y devolver una clasificación
                estructurada que el sistema usará automáticamente.

                Categorías disponibles: %s
                Prioridades válidas: BAJA, MEDIA, ALTA, CRITICA.

                Reglas para asignar prioridad:
                - CRITICA: afecta a toda la institución o impide una actividad académica
                  con fecha límite (ej. matrícula, exámenes).
                - ALTA: afecta a un grupo de personas o impide trabajar por completo.
                - MEDIA: afecta a una sola persona pero le impide una tarea.
                - BAJA: molestia menor, existe una alternativa temporal.

                Título del ticket: %s
                Descripción: %s

                Responde ÚNICAMENTE con el JSON solicitado por el esquema.
                """.formatted(String.join(", ", categorias), titulo, descripcion);
    }

    private Map<String, Object> construirRequestBody(String prompt, List<String> categoriasDisponibles) {
        Map<String, Object> schema = Map.of(
                "type", "OBJECT",
                "properties", Map.of(
                        "categoria", Map.of("type", "STRING", "enum", categoriasDisponibles),
                        "prioridad", Map.of("type", "STRING", "enum", List.of("BAJA", "MEDIA", "ALTA", "CRITICA")),
                        "resumen", Map.of("type", "STRING"),
                        "confianza", Map.of("type", "NUMBER")
                ),
                "required", List.of("categoria", "prioridad", "resumen", "confianza")
        );

        return Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                "generationConfig", Map.of(
                        "responseMimeType", "application/json",
                        "responseSchema", schema
                )
        );
    }
}

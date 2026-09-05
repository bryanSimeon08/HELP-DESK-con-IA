package com.helpdeskai.ia.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/**
 * Salida estructurada que exige el prompt a Gemini. Coincide 1:1 con el
 * responseSchema enviado en la petición (ver GeminiClient).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AnalisisIaResultado(
        String categoria,
        String prioridad,
        String resumen,
        BigDecimal confianza
) {
}

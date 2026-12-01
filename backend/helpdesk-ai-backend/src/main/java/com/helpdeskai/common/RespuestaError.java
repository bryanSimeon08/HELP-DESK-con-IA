package com.helpdeskai.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * El único formato de error de toda la API, lo genere un controlador (GlobalExceptionHandler)
 * o un filtro que responde antes de llegar a él (401/403 de Spring Security, 429 del límite
 * de peticiones). Angular lo lee siempre igual (interface ErrorApi):
 *
 * <pre>
 * { "timestamp": "2026-11-25T19:05:12-05:00", "status": 404, "error": "Not Found",
 *   "mensaje": "Categoría no encontrada", "ruta": "/api/categorias/99",
 *   "errores": { "campo": "mensaje" } }      ← solo en errores de validación
 * </pre>
 */
public final class RespuestaError {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private RespuestaError() {
    }

    public static Map<String, Object> cuerpo(HttpStatusCode status, String mensaje, String ruta,
                                             Map<String, String> errores) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", OffsetDateTime.now().toString());
        body.put("status", status.value());
        HttpStatus conocido = HttpStatus.resolve(status.value());
        body.put("error", conocido != null ? conocido.getReasonPhrase() : "Error");
        body.put("mensaje", mensaje);
        body.put("ruta", ruta);
        if (errores != null && !errores.isEmpty()) {
            body.put("errores", errores);
        }
        return body;
    }

    /** Para los filtros, que escriben la respuesta directamente (no pasan por un controlador). */
    public static void escribir(HttpServletRequest request, HttpServletResponse response,
                                HttpStatus status, String mensaje) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(JSON.writeValueAsString(cuerpo(status, mensaje, request.getRequestURI(), null)));
    }
}

package com.helpdeskai.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.OffsetDateTime;

/**
 * Respuestas JSON para los errores que Spring Security genera ANTES de llegar al
 * controlador, con el mismo formato que el GlobalExceptionHandler:
 *
 *  - 401 Unauthorized: no sé quién eres (sin token, token inválido, alterado o vencido).
 *  - 403 Forbidden: sé quién eres, pero tu rol no tiene permiso para ese recurso.
 */
@Component
public class RespuestasSeguridad {

    public AuthenticationEntryPoint noAutenticado() {
        return (request, response, ex) ->
                escribir(response, HttpStatus.UNAUTHORIZED, "Token ausente, inválido o vencido. Inicia sesión nuevamente.");
    }

    public AccessDeniedHandler accesoDenegado() {
        return (request, response, ex) ->
                escribir(response, HttpStatus.FORBIDDEN, "No tienes permisos para realizar esta acción.");
    }

    private void escribir(HttpServletResponse response, HttpStatus status, String mensaje) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(
                "{\"timestamp\":\"" + OffsetDateTime.now() + "\"," +
                "\"status\":" + status.value() + "," +
                "\"mensaje\":\"" + mensaje + "\"}"
        );
    }
}

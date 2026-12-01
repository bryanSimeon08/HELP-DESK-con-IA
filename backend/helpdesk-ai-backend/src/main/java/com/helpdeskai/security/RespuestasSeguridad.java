package com.helpdeskai.security;

import com.helpdeskai.common.RespuestaError;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/**
 * Respuestas JSON para los errores que Spring Security genera ANTES de llegar al
 * controlador, con el mismo formato que el GlobalExceptionHandler (ver RespuestaError):
 *
 *  - 401 Unauthorized: no sé quién eres (sin token, token inválido, alterado o vencido).
 *  - 403 Forbidden: sé quién eres, pero tu rol no tiene permiso para ese recurso.
 */
@Component
public class RespuestasSeguridad {

    public AuthenticationEntryPoint noAutenticado() {
        return (request, response, ex) -> RespuestaError.escribir(request, response, HttpStatus.UNAUTHORIZED,
                "Token ausente, inválido o vencido. Inicia sesión nuevamente.");
    }

    public AccessDeniedHandler accesoDenegado() {
        return (request, response, ex) -> RespuestaError.escribir(request, response, HttpStatus.FORBIDDEN,
                "No tienes permisos para realizar esta acción.");
    }
}

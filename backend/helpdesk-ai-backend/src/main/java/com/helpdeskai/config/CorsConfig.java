package com.helpdeskai.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * CORS global (Semana 16). El navegador considera "otro origen" a cualquier cambio de
 * protocolo, dominio o puerto: Angular (:4200) y esta API (:8080) lo son. Antes de cada
 * petición con token, el navegador manda un preflight OPTIONS sin token; SecurityConfig lo
 * deja pasar con .cors() y esta configuración decide si el origen está autorizado.
 *
 * Los orígenes salen de app.cors.origenes (variable CORS_ORIGINS): en desarrollo
 * http://localhost:4200 y en producción el dominio real del frontend. Nunca "*": abriría
 * la API a cualquier sitio web.
 */
@Configuration
public class CorsConfig {

    @Bean
    public CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.origenes}") String origenes) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(separar(origenes));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        // SockJS (chat en vivo) hace sus peticiones con credenciales: el navegador exige este permiso.
        config.setAllowCredentials(true);
        // El navegador guarda la respuesta del preflight 1 hora: menos OPTIONS repetidos.
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        // /api (REST), /ws (WebSocket del chat) y /archivos (adjuntos).
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    private static List<String> separar(String origenes) {
        List<String> lista = Arrays.stream(origenes.split(","))
                .map(String::trim)
                .map(o -> o.endsWith("/") ? o.substring(0, o.length() - 1) : o)
                .filter(o -> !o.isEmpty())
                .toList();
        if (lista.contains("*")) {
            throw new IllegalStateException("app.cors.origenes no puede ser \"*\": indica los dominios del frontend.");
        }
        return lista;
    }
}

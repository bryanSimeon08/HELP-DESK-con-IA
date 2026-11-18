package com.helpdeskai.config;

import com.helpdeskai.adjuntos.AlmacenamientoArchivosService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Duration;

/**
 * Sirve los adjuntos guardados en disco en GET /archivos/**. El manejador de recursos de
 * Spring ya bloquea rutas como "../", no lista carpetas y responde el Content-Type según la
 * extensión (que fija AlmacenamientoArchivosService).
 */
@Configuration
@RequiredArgsConstructor
public class ArchivosConfig implements WebMvcConfigurer {

    private final AlmacenamientoArchivosService almacenamiento;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String ubicacion = almacenamiento.getDirectorio().toUri().toString();
        if (!ubicacion.endsWith("/")) {
            ubicacion += "/";
        }
        registry.addResourceHandler(AlmacenamientoArchivosService.RUTA_PUBLICA + "**")
                .addResourceLocations(ubicacion)
                // El nombre de cada archivo es único y nunca cambia: se puede guardar en caché.
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePrivate());
    }
}

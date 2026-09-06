package com.helpdeskai.adjuntos;

import com.helpdeskai.common.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import jakarta.annotation.PostConstruct;

/**
 * Sube archivos al bucket de Supabase Storage vía su API REST, usando la
 * service_role key (nunca la anon key: esta clave se queda solo en el
 * backend, jamás llega al frontend). El backend ya bypassa RLS de Postgres
 * conectándose directo por JDBC; para Storage el equivalente es esta key.
 */
@Service
public class SupabaseStorageService {

    private static final Logger log = LoggerFactory.getLogger(SupabaseStorageService.class);

    private final RestClient restClient;
    private final String serviceKey;
    private final String bucket;
    private final String publicUrlBase;
    private final boolean habilitado;

    public SupabaseStorageService(
            @Value("${app.storage.supabase-url}") String supabaseUrl,
            @Value("${app.storage.supabase-service-key}") String serviceKey,
            @Value("${app.storage.bucket}") String bucket
    ) {
        this.serviceKey = serviceKey;
        this.bucket = bucket;
        this.habilitado = supabaseUrl != null && !supabaseUrl.isBlank() && serviceKey != null && !serviceKey.isBlank();
        this.restClient = RestClient.builder().baseUrl(supabaseUrl == null ? "" : supabaseUrl).build();
        this.publicUrlBase = (supabaseUrl == null ? "" : supabaseUrl) + "/storage/v1/object/public/" + bucket + "/";
    }

    @PostConstruct
    void crearBucketSiNoExiste() {
        if (!habilitado) {
            log.warn("SUPABASE_URL/SUPABASE_SERVICE_KEY no configurados: la carga de adjuntos quedará deshabilitada.");
            return;
        }
        try {
            restClient.post()
                    .uri("/storage/v1/bucket")
                    .header("Authorization", "Bearer " + serviceKey)
                    .header("apikey", serviceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(java.util.Map.of("id", bucket, "name", bucket, "public", true))
                    .retrieve()
                    .toBodilessEntity();
            log.info("Bucket de Storage '{}' creado", bucket);
        } catch (Exception e) {
            log.debug("Bucket '{}' ya existe o no se pudo crear (se asume que ya existe): {}", bucket, e.getMessage());
        }
    }

    public String subir(String path, byte[] contenido, String contentType) {
        if (!habilitado) {
            throw new BusinessException("La carga de archivos no está disponible en este momento.");
        }
        restClient.put()
                .uri("/storage/v1/object/{bucket}/{path}", bucket, path)
                .header("Authorization", "Bearer " + serviceKey)
                .header("apikey", serviceKey)
                .contentType(MediaType.parseMediaType(contentType != null ? contentType : "application/octet-stream"))
                .body(contenido)
                .retrieve()
                .toBodilessEntity();
        return publicUrlBase + path;
    }

    public boolean estaHabilitado() {
        return habilitado;
    }
}

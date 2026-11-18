package com.helpdeskai.adjuntos;

import com.helpdeskai.common.BusinessException;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;

/**
 * Guarda los adjuntos en una carpeta del servidor (app.storage.directorio) y arma su URL
 * pública. Los archivos se sirven en /archivos/** (ver ArchivosConfig).
 *
 * Cada archivo se guarda como "tickets/{idTicket}/{uuid}.{ext}":
 *  - el UUID hace que la URL sea imposible de adivinar (la ruta es pública porque el
 *    solicitante no tiene cuenta y un &lt;img&gt; no puede enviar el JWT);
 *  - la extensión la decide el servidor según el tipo validado, nunca la del nombre que
 *    mandó el cliente: así un "pagina.html" disfrazado de imagen no se sirve como HTML.
 */
@Service
public class AlmacenamientoArchivosService {

    private static final Logger log = LoggerFactory.getLogger(AlmacenamientoArchivosService.class);

    public static final String RUTA_PUBLICA = "/archivos/";

    private static final Map<String, String> EXTENSIONES = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp",
            "image/gif", "gif",
            "application/pdf", "pdf"
    );

    private final Path directorio;
    private final String urlPublicaBase;

    public AlmacenamientoArchivosService(
            @Value("${app.storage.directorio}") String directorio,
            @Value("${app.storage.url-publica}") String urlPublica
    ) {
        this.directorio = Path.of(directorio).toAbsolutePath().normalize();
        this.urlPublicaBase = urlPublica.replaceAll("/+$", "") + RUTA_PUBLICA;
    }

    @PostConstruct
    void crearDirectorio() throws IOException {
        Files.createDirectories(directorio);
        log.info("Los adjuntos se guardan en {}", directorio);
    }

    public static boolean tipoPermitido(String contentType) {
        return contentType != null && EXTENSIONES.containsKey(contentType);
    }

    /**
     * Guarda el archivo y devuelve su clave (ruta relativa a la carpeta de adjuntos).
     *
     * @throws BusinessException si el contenido no corresponde al tipo declarado
     */
    public String guardar(Long ticketId, byte[] contenido, String contentType) {
        if (!tipoPermitido(contentType)) {
            throw new BusinessException("Solo se permiten imágenes (JPG, PNG, WEBP, GIF) o archivos PDF");
        }
        if (!contenidoCoincideConTipo(contenido, contentType)) {
            throw new BusinessException("El contenido del archivo no corresponde a una imagen o PDF válido");
        }

        String clave = "tickets/" + ticketId + "/" + UUID.randomUUID() + "." + EXTENSIONES.get(contentType);
        Path destino = ubicar(clave);
        try {
            Files.createDirectories(destino.getParent());
            Files.write(destino, contenido, StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar el adjunto en " + destino, e);
        }
        return clave;
    }

    /** Borra un archivo ya guardado (por ejemplo, si después falló el registro en la BD). */
    public void eliminar(String clave) {
        try {
            Files.deleteIfExists(ubicar(clave));
        } catch (IOException e) {
            log.warn("No se pudo borrar el adjunto huérfano {}", clave, e);
        }
    }

    /**
     * URL pública de un adjunto. Lo guardado en la BD es la clave relativa; si es un enlace
     * absoluto (datos antiguos) se devuelve tal cual.
     */
    public String urlPublica(String urlStorage) {
        if (urlStorage == null || urlStorage.startsWith("http://") || urlStorage.startsWith("https://")) {
            return urlStorage;
        }
        return urlPublicaBase + urlStorage;
    }

    public Path getDirectorio() {
        return directorio;
    }

    private Path ubicar(String clave) {
        Path ruta = directorio.resolve(clave).normalize();
        if (!ruta.startsWith(directorio)) {
            throw new IllegalArgumentException("Ruta de adjunto fuera de la carpeta permitida: " + clave);
        }
        return ruta;
    }

    /** Revisa los primeros bytes ("firma") del archivo según su tipo. */
    static boolean contenidoCoincideConTipo(byte[] c, String contentType) {
        return switch (contentType) {
            case "image/jpeg" -> empiezaCon(c, 0, (byte) 0xFF, (byte) 0xD8, (byte) 0xFF);
            case "image/png" -> empiezaCon(c, 0, (byte) 0x89, (byte) 'P', (byte) 'N', (byte) 'G');
            case "image/gif" -> empiezaCon(c, 0, ascii("GIF8"));
            case "image/webp" -> empiezaCon(c, 0, ascii("RIFF")) && empiezaCon(c, 8, ascii("WEBP"));
            case "application/pdf" -> empiezaCon(c, 0, ascii("%PDF"));
            default -> false;
        };
    }

    private static byte[] ascii(String texto) {
        return texto.getBytes(StandardCharsets.US_ASCII);
    }

    private static boolean empiezaCon(byte[] contenido, int desde, byte... firma) {
        return contenido.length >= desde + firma.length
                && Arrays.equals(contenido, desde, desde + firma.length, firma, 0, firma.length);
    }
}

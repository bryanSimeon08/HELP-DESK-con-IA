package com.helpdeskai.adjuntos;

import com.helpdeskai.common.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class AlmacenamientoArchivosServiceTest {

    static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};

    @TempDir
    Path carpeta;

    private AlmacenamientoArchivosService servicio() {
        return new AlmacenamientoArchivosService(carpeta.toString(), "http://localhost:8080/");
    }

    @Test
    void guardaConNombreAleatorioYExtensionSegunElTipo() throws Exception {
        String clave = servicio().guardar(7L, PNG, "image/png");

        assertTrue(clave.matches("tickets/7/[0-9a-f-]{36}\\.png"), clave);
        assertArrayEquals(PNG, Files.readAllBytes(carpeta.resolve(clave)));
    }

    @Test
    void rechazaUnArchivoCuyoContenidoNoCoincideConElTipoDeclarado() {
        byte[] html = "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8);
        assertThrows(BusinessException.class, () -> servicio().guardar(7L, html, "image/png"));
    }

    @Test
    void rechazaTiposNoPermitidos() {
        assertThrows(BusinessException.class, () -> servicio().guardar(7L, PNG, "text/html"));
    }

    @Test
    void armaLaUrlPublicaYRespetaEnlacesAntiguos() {
        AlmacenamientoArchivosService servicio = servicio();
        assertEquals("http://localhost:8080/archivos/tickets/7/a.png", servicio.urlPublica("tickets/7/a.png"));
        assertEquals("https://otro.servidor/x.png", servicio.urlPublica("https://otro.servidor/x.png"));
    }
}

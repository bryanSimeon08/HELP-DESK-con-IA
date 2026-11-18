package com.helpdeskai.adjuntos.dto;

import com.helpdeskai.adjuntos.Adjunto;
import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;

@Getter
@Builder
public class AdjuntoResponse {
    private Long id;
    private Long ticketId;
    private String nombreArchivo;
    private String url;
    private OffsetDateTime fechaSubida;

    /** @param url URL pública ya resuelta (ver AlmacenamientoArchivosService.urlPublica). */
    public static AdjuntoResponse desde(Adjunto a, String url) {
        return AdjuntoResponse.builder()
                .id(a.getId())
                .ticketId(a.getTicket().getId())
                .nombreArchivo(a.getNombreArchivo())
                .url(url)
                .fechaSubida(a.getFechaSubida())
                .build();
    }
}

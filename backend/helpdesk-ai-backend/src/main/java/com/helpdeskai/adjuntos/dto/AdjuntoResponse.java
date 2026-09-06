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

    public static AdjuntoResponse desde(Adjunto a) {
        return AdjuntoResponse.builder()
                .id(a.getId())
                .ticketId(a.getTicket().getId())
                .nombreArchivo(a.getNombreArchivo())
                .url(a.getUrlStorage())
                .fechaSubida(a.getFechaSubida())
                .build();
    }
}

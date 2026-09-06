package com.helpdeskai.comentarios.dto;

import com.helpdeskai.comentarios.AutorTipo;
import com.helpdeskai.comentarios.Comentario;
import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;

@Getter
@Builder
public class ComentarioResponse {
    private Long id;
    private Long ticketId;
    private AutorTipo autorTipo;
    private String mensaje;
    private OffsetDateTime fecha;

    public static ComentarioResponse desde(Comentario c) {
        return ComentarioResponse.builder()
                .id(c.getId())
                .ticketId(c.getTicket().getId())
                .autorTipo(c.getAutorTipo())
                .mensaje(c.getMensaje())
                .fecha(c.getFecha())
                .build();
    }
}

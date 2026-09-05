package com.helpdeskai.ia.dto;

import com.helpdeskai.ia.AnalisisIA;
import com.helpdeskai.ia.FeedbackTecnico;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Getter
@Builder
public class AnalisisIaResponse {
    private Long ticketId;
    private String categoriaSugerida;
    private String prioridadSugerida;
    private String resumen;
    private BigDecimal confianza;
    private FeedbackTecnico feedbackTecnico;
    private OffsetDateTime fechaAnalisis;

    public static AnalisisIaResponse desde(AnalisisIA a) {
        return AnalisisIaResponse.builder()
                .ticketId(a.getTicket().getId())
                .categoriaSugerida(a.getCategoriaSugerida())
                .prioridadSugerida(a.getPrioridadSugerida())
                .resumen(a.getResumen())
                .confianza(a.getConfianza())
                .feedbackTecnico(a.getFeedbackTecnico())
                .fechaAnalisis(a.getFechaAnalisis())
                .build();
    }
}

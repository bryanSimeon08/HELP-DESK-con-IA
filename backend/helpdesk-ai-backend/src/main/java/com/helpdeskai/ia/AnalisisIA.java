package com.helpdeskai.ia;

import com.helpdeskai.tickets.Ticket;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Salida ESTRUCTURADA del análisis de IA para un ticket (no es un historial de chat).
 * Se guarda 1:1 con el ticket para poder medir la efectividad de la IA
 * (feedbackTecnico: si el técnico aceptó o corrigió la sugerencia).
 */
@Entity
@Table(name = "analisis_ia")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnalisisIA {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_id", nullable = false, unique = true)
    private Ticket ticket;

    @Column(name = "categoria_sugerida", length = 80)
    private String categoriaSugerida;

    @Column(name = "prioridad_sugerida", length = 20)
    private String prioridadSugerida;

    @Column(columnDefinition = "text")
    private String resumen;

    private BigDecimal confianza;

    @Enumerated(EnumType.STRING)
    @Column(name = "feedback_tecnico", nullable = false, length = 20)
    @Builder.Default
    private FeedbackTecnico feedbackTecnico = FeedbackTecnico.PENDIENTE;

    @Column(name = "fecha_analisis", insertable = false, updatable = false)
    private OffsetDateTime fechaAnalisis;
}

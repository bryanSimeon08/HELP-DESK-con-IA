package com.helpdeskai.historial;

import com.helpdeskai.tickets.Ticket;
import com.helpdeskai.usuarios.Usuario;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

/**
 * Registro de cada vez que un ticket cambia de técnico: quién lo tenía, a quién pasó y quién
 * hizo el cambio (el propio técnico al "tomarlo" o un administrador al asignarlo).
 */
@Entity
@Table(name = "historial_asignaciones")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HistorialAsignacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_id", nullable = false)
    private Ticket ticket;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asignado_anterior")
    private Usuario asignadoAnterior;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asignado_a", nullable = false)
    private Usuario asignadoA;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asignado_por")
    private Usuario asignadoPor;

    @Column(name = "fecha", insertable = false, updatable = false)
    private OffsetDateTime fecha;
}

package com.helpdeskai.tickets;

import com.helpdeskai.categorias.Categoria;
import com.helpdeskai.solicitantes.Solicitante;
import com.helpdeskai.usuarios.Usuario;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "tickets")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = false, columnDefinition = "text")
    private String descripcion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private PrioridadTicket prioridad = PrioridadTicket.MEDIA;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private EstadoTicket estado = EstadoTicket.NUEVO;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "creado_por_solicitante_id")
    private Solicitante creadoPorSolicitante;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asignado_a")
    private Usuario asignadoA;

    @Column(name = "codigo_seguimiento", insertable = false, updatable = false, columnDefinition = "uuid")
    private UUID codigoSeguimiento;

    @Column(name = "fecha_creacion", insertable = false, updatable = false)
    private OffsetDateTime fechaCreacion;

    @Column(name = "fecha_actualizacion")
    private OffsetDateTime fechaActualizacion;

    @Column(name = "sla_vencimiento")
    private OffsetDateTime slaVencimiento;

    @Column(name = "calificacion_satisfaccion")
    private Integer calificacionSatisfaccion;

    @Column(name = "comentario_satisfaccion", columnDefinition = "text")
    private String comentarioSatisfaccion;

    @PrePersist
    @PreUpdate
    private void actualizarFecha() {
        this.fechaActualizacion = OffsetDateTime.now();
    }
}

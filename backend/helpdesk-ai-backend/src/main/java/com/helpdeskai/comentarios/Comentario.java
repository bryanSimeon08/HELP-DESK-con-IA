package com.helpdeskai.comentarios;

import com.helpdeskai.tickets.Ticket;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

@Entity
@Table(name = "comentarios")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Comentario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_id", nullable = false)
    private Ticket ticket;

    @Enumerated(EnumType.STRING)
    @Column(name = "autor_tipo", nullable = false, length = 20)
    private AutorTipo autorTipo;

    @Column(name = "autor_id")
    private Long autorId; // null cuando autorTipo = IA

    @Column(nullable = false, columnDefinition = "text")
    private String mensaje;

    @Column(name = "fecha", insertable = false, updatable = false)
    private OffsetDateTime fecha;
}

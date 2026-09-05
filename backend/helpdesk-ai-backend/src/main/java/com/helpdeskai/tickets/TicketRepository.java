package com.helpdeskai.tickets;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    Optional<Ticket> findByCodigoSeguimiento(UUID codigoSeguimiento);

    java.util.List<Ticket> findByEstado(EstadoTicket estado);

    java.util.List<Ticket> findByAsignadoAId(Long usuarioId);
}

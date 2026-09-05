package com.helpdeskai.historial;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistorialEstadoRepository extends JpaRepository<HistorialEstado, Long> {
    List<HistorialEstado> findByTicketIdOrderByFechaAsc(Long ticketId);
}

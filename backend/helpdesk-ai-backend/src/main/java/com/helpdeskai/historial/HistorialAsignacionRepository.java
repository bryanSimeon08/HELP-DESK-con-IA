package com.helpdeskai.historial;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistorialAsignacionRepository extends JpaRepository<HistorialAsignacion, Long> {
    List<HistorialAsignacion> findByTicketIdOrderByIdAsc(Long ticketId);
}

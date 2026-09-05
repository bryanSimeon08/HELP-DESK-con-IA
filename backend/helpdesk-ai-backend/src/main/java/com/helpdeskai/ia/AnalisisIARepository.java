package com.helpdeskai.ia;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AnalisisIARepository extends JpaRepository<AnalisisIA, Long> {
    Optional<AnalisisIA> findByTicketId(Long ticketId);
}

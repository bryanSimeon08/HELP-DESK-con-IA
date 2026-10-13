package com.helpdeskai.ia;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface AnalisisIARepository extends JpaRepository<AnalisisIA, Long> {
    Optional<AnalisisIA> findByTicketId(Long ticketId);

    // Cada fila: [FeedbackTecnico, Long cantidad]
    @Query("SELECT a.feedbackTecnico, COUNT(a) FROM AnalisisIA a GROUP BY a.feedbackTecnico")
    List<Object[]> contarPorFeedback();
}

package com.helpdeskai.sla;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SlaConfigRepository extends JpaRepository<SlaConfig, Long> {
    Optional<SlaConfig> findByCategoriaIdAndPrioridad(Long categoriaId, String prioridad);
    Optional<SlaConfig> findByCategoriaIdIsNullAndPrioridad(String prioridad);
}

package com.helpdeskai.kb;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ArticuloKbRepository extends JpaRepository<ArticuloKb, Long> {
    List<ArticuloKb> findByTituloContainingIgnoreCaseOrContenidoContainingIgnoreCase(String titulo, String contenido);
}

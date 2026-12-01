package com.helpdeskai.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Optional;

public interface TokenRecuperacionRepository extends JpaRepository<TokenRecuperacion, Long> {

    Optional<TokenRecuperacion> findByTokenHash(String tokenHash);

    /** Al pedir un enlace nuevo, los anteriores de ese usuario dejan de servir. */
    @Transactional
    @Modifying
    @Query("update TokenRecuperacion t set t.fechaUso = :ahora where t.usuario.id = :usuarioId and t.fechaUso is null")
    int anularPendientesDe(@Param("usuarioId") Long usuarioId, @Param("ahora") OffsetDateTime ahora);

    @Transactional
    @Modifying
    @Query("delete from TokenRecuperacion t where t.fechaExpiracion < :limite")
    int borrarAntiguos(@Param("limite") OffsetDateTime limite);
}

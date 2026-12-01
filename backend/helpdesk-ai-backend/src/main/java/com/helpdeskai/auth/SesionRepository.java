package com.helpdeskai.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

public interface SesionRepository extends JpaRepository<Sesion, UUID> {

    /** Lo consulta el filtro JWT en cada petición: una búsqueda por clave primaria. */
    boolean existsByIdAndFechaRevocacionIsNullAndFechaExpiracionAfter(UUID id, OffsetDateTime ahora);

    @Transactional
    @Modifying
    @Query("update Sesion s set s.fechaRevocacion = :ahora where s.id = :id and s.fechaRevocacion is null")
    int revocar(@Param("id") UUID id, @Param("ahora") OffsetDateTime ahora);

    @Transactional
    @Modifying
    @Query("update Sesion s set s.fechaRevocacion = :ahora where s.usuario.id = :usuarioId and s.fechaRevocacion is null")
    int revocarTodasDe(@Param("usuarioId") Long usuarioId, @Param("ahora") OffsetDateTime ahora);

    @Transactional
    @Modifying
    @Query("""
            update Sesion s set s.fechaRevocacion = :ahora
            where s.usuario.id = :usuarioId and s.id <> :excepto and s.fechaRevocacion is null
            """)
    int revocarOtrasDe(@Param("usuarioId") Long usuarioId, @Param("excepto") UUID excepto,
                       @Param("ahora") OffsetDateTime ahora);

    /** Limpieza: sesiones vencidas o revocadas antes de la fecha límite. */
    @Transactional
    @Modifying
    @Query("delete from Sesion s where s.fechaExpiracion < :limite or s.fechaRevocacion < :limite")
    int borrarAntiguas(@Param("limite") OffsetDateTime limite);
}

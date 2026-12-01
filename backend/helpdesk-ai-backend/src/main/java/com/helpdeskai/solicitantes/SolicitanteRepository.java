package com.helpdeskai.solicitantes;

import com.helpdeskai.tickets.EstadoTicket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;

public interface SolicitanteRepository extends JpaRepository<Solicitante, Long> {

    /**
     * Reemplaza los datos personales de los solicitantes que tienen tickets y TODOS están cerrados
     * desde antes del límite. El correo queda como anonimo-{id}@anonimizado.invalid (dominio que
     * no existe a propósito: nunca se le enviará nada).
     */
    @Modifying
    @Query("""
            update Solicitante s
               set s.nombre = 'Solicitante anonimizado',
                   s.email = concat('anonimo-', cast(s.id as String), '@anonimizado.invalid'),
                   s.telefono = null,
                   s.fechaAnonimizacion = :ahora
             where s.fechaAnonimizacion is null
               and exists (select t.id from Ticket t where t.creadoPorSolicitante = s)
               and not exists (select t.id from Ticket t
                                where t.creadoPorSolicitante = s
                                  and (t.estado <> :cerrado or t.fechaActualizacion >= :limite))
            """)
    int anonimizarConTicketsCerradosAntesDe(@Param("limite") OffsetDateTime limite,
                                             @Param("cerrado") EstadoTicket cerrado,
                                             @Param("ahora") OffsetDateTime ahora);
}

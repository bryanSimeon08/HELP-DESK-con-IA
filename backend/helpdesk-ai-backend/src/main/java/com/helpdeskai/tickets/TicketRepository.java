package com.helpdeskai.tickets;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    Optional<Ticket> findByCodigoSeguimiento(UUID codigoSeguimiento);

    // ---------- Consultas con JOIN FETCH ----------
    // Traen el ticket junto con su categoría y técnico en UNA sola consulta,
    // evitando el problema N+1 (una consulta extra por cada relación lazy).

    @Query("SELECT t FROM Ticket t LEFT JOIN FETCH t.categoria LEFT JOIN FETCH t.asignadoA " +
           "ORDER BY t.fechaCreacion DESC")
    List<Ticket> listarConRelaciones();

    @Query("SELECT t FROM Ticket t LEFT JOIN FETCH t.categoria LEFT JOIN FETCH t.asignadoA WHERE t.id = :id")
    Optional<Ticket> buscarPorIdConRelaciones(@Param("id") Long id);

    @Query("SELECT t FROM Ticket t LEFT JOIN FETCH t.categoria LEFT JOIN FETCH t.asignadoA " +
           "WHERE t.codigoSeguimiento = :codigo")
    Optional<Ticket> buscarPorCodigoConRelaciones(@Param("codigo") UUID codigo);

    // Búsqueda con filtros opcionales mediante parámetros con nombre (nunca se
    // concatena texto del usuario en la consulta: evita inyección JPQL/SQL).
    // :patron siempre llega con valor ("%" + texto + "%"); si no hay texto es "%%".
    @Query("SELECT t FROM Ticket t LEFT JOIN FETCH t.categoria LEFT JOIN FETCH t.asignadoA " +
           "WHERE (:estado IS NULL OR t.estado = :estado) " +
           "AND (:prioridad IS NULL OR t.prioridad = :prioridad) " +
           "AND (LOWER(t.titulo) LIKE :patron OR LOWER(t.descripcion) LIKE :patron) " +
           "ORDER BY t.fechaCreacion DESC")
    List<Ticket> buscar(@Param("estado") EstadoTicket estado,
                        @Param("prioridad") PrioridadTicket prioridad,
                        @Param("patron") String patron);

    @Query("SELECT COUNT(t) FROM Ticket t WHERE t.asignadoA.id = :usuarioId AND t.estado NOT IN :estadosCerrados")
    long contarActivosDeTecnico(@Param("usuarioId") Long usuarioId,
                                @Param("estadosCerrados") Collection<EstadoTicket> estadosCerrados);

    // ---------- Agregaciones para el dashboard ----------
    // Se calculan en la base de datos (COUNT / AVG / GROUP BY) en lugar de traer
    // todos los tickets a memoria y contarlos en Java.

    @Query("SELECT COUNT(t) FROM Ticket t WHERE t.estado IN :estados")
    long contarPorEstados(@Param("estados") Collection<EstadoTicket> estados);

    @Query("SELECT COUNT(t) FROM Ticket t WHERE t.asignadoA IS NULL AND t.estado <> :cerrado")
    long contarSinAsignar(@Param("cerrado") EstadoTicket cerrado);

    @Query("SELECT COUNT(t) FROM Ticket t WHERE t.estado NOT IN :estadosCerrados AND t.slaVencimiento < :ahora")
    long contarVencidos(@Param("estadosCerrados") Collection<EstadoTicket> estadosCerrados,
                        @Param("ahora") OffsetDateTime ahora);

    @Query("SELECT AVG(t.calificacionSatisfaccion) FROM Ticket t WHERE t.calificacionSatisfaccion IS NOT NULL")
    Double promedioCalificacion();

    @Query("SELECT COUNT(t) FROM Ticket t WHERE t.calificacionSatisfaccion IS NOT NULL")
    long contarCalificaciones();

    // Para cada ticket terminado: cuándo se creó y la PRIMERA vez que pasó a RESUELTO o CERRADO,
    // según el historial de estados. No se usa fechaActualizacion porque cambia con cualquier
    // edición posterior (p. ej. el cierre automático días después) e inflaría el promedio.
    @Query("SELECT t.fechaCreacion, MIN(h.fecha) FROM HistorialEstado h JOIN h.ticket t " +
           "WHERE t.estado IN :estados AND h.estadoNuevo IN :nombresTerminados " +
           "AND t.fechaCreacion IS NOT NULL AND h.fecha IS NOT NULL " +
           "GROUP BY t.id, t.fechaCreacion")
    List<Object[]> fechasDeResolucion(@Param("estados") Collection<EstadoTicket> estados,
                                      @Param("nombresTerminados") Collection<String> nombresTerminados);

    // La calificación del solicitante no es "actividad" del ticket: se guarda con un UPDATE
    // directo que no pasa por @PreUpdate, así no cambia fechaActualizacion (de la que depende
    // el cierre automático de tickets resueltos).
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE Ticket t SET t.calificacionSatisfaccion = :calificacion, t.comentarioSatisfaccion = :comentario " +
           "WHERE t.id = :id")
    int guardarCalificacion(@Param("id") Long id,
                            @Param("calificacion") int calificacion,
                            @Param("comentario") String comentario);

    @Query("SELECT t.estado, COUNT(t) FROM Ticket t GROUP BY t.estado ORDER BY COUNT(t) DESC")
    List<Object[]> contarAgrupadoPorEstado();

    @Query("SELECT t.prioridad, COUNT(t) FROM Ticket t GROUP BY t.prioridad ORDER BY COUNT(t) DESC")
    List<Object[]> contarAgrupadoPorPrioridad();

    @Query("SELECT c.nombre, COUNT(t) FROM Ticket t JOIN t.categoria c GROUP BY c.nombre ORDER BY COUNT(t) DESC")
    List<Object[]> contarAgrupadoPorCategoria();

    @Query("SELECT u.nombre, COUNT(t) FROM Ticket t JOIN t.asignadoA u GROUP BY u.nombre ORDER BY COUNT(t) DESC")
    List<Object[]> contarAgrupadoPorTecnico();

    // ---------- Actualización masiva (@Modifying) ----------

    @Query("SELECT t FROM Ticket t WHERE t.estado = :resuelto AND t.fechaActualizacion < :limite")
    List<Ticket> buscarResueltosAntesDe(@Param("resuelto") EstadoTicket resuelto,
                                        @Param("limite") OffsetDateTime limite);

    // UPDATE masivo: devuelve cuántas filas cambió. flushAutomatically envía antes los
    // INSERT pendientes (historial); clearAutomatically limpia el contexto de persistencia
    // para que no queden entidades desactualizadas en memoria.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE Ticket t SET t.estado = :cerrado, t.fechaActualizacion = :ahora WHERE t.id IN :ids")
    int cerrarTickets(@Param("ids") Collection<Long> ids,
                      @Param("cerrado") EstadoTicket cerrado,
                      @Param("ahora") OffsetDateTime ahora);
}

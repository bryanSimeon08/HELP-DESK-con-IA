import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { mensajeDeError } from '../api/http';
import { adjuntoApi, ticketApi, usuarioApi } from '../api/services';
import type { AnalisisIa, EstadoTicket, Ticket, Usuario } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { AdjuntosLista, ChatInput, ChatThread, useTicketEnVivo } from '../components/Chat';
import { Alerta, EstadoBadge, PrioridadChip } from '../components/TicketBadges';
import { formatearFecha } from '../utils/fechas';

/** A qué estados se puede pasar desde cada uno (las mismas reglas que valida el backend). */
const TRANSICIONES: Record<EstadoTicket, EstadoTicket[]> = {
  NUEVO: ['EN_PROGRESO', 'RESUELTO', 'CERRADO'],
  EN_PROGRESO: ['RESUELTO', 'CERRADO'],
  RESUELTO: ['EN_PROGRESO', 'CERRADO'],
  CERRADO: [],
};

function etiquetaDestino(actual: EstadoTicket, destino: EstadoTicket): string {
  if (actual === 'RESUELTO' && destino === 'EN_PROGRESO') return 'Reabrir (en progreso)';
  return { NUEVO: 'Nuevo', EN_PROGRESO: 'En progreso', RESUELTO: 'Resuelto', CERRADO: 'Cerrado' }[destino];
}

export default function DetalleTicket() {
  const ticketId = Number(useParams().id);
  const { esAdmin } = useAuth();

  const [ticket, setTicket] = useState<Ticket | null>(null);
  const [analisisIa, setAnalisisIa] = useState<AnalisisIa | null>(null);

  // El personal lee el historial por los endpoints con JWT (por id); el canal en vivo es el del código.
  const vivo = useTicketEnVivo(
    ticket?.codigoSeguimiento ?? null,
    async () => {
      const [actual, comentarios, adjuntos] = await Promise.all([
        ticketApi.obtener(ticketId),
        ticketApi.listarComentarios(ticketId),
        adjuntoApi.listarPorTicket(ticketId),
      ]);
      return { ticket: actual, comentarios, adjuntos };
    },
    (actualizado) => {
      setTicket(actualizado);
      // Si el análisis de la IA terminó mientras se miraba el ticket, se carga ahora.
      if (!analisisIa) {
        ticketApi.obtenerAnalisisIa(ticketId).then(setAnalisisIa).catch(() => {});
      }
    }
  );

  const [tecnicos, setTecnicos] = useState<Usuario[]>([]);
  const [cargando, setCargando] = useState(true);
  const [cargandoIa, setCargandoIa] = useState(true);
  const [subiendoArchivo, setSubiendoArchivo] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [mensajeExito, setMensajeExito] = useState<string | null>(null);

  const [tecnicoId, setTecnicoId] = useState('');
  const [nuevoEstado, setNuevoEstado] = useState<EstadoTicket>('EN_PROGRESO');
  const [comentarioSolucion, setComentarioSolucion] = useState('');

  const actualizarTicket = (t: Ticket) => {
    setTicket(t);
    setNuevoEstado(TRANSICIONES[t.estado][0] ?? t.estado);
  };

  const cargar = useCallback(() => {
    ticketApi
      .obtener(ticketId)
      .then(actualizarTicket)
      .catch(() => setError('No se pudo cargar el ticket.'))
      .finally(() => setCargando(false));
  }, [ticketId]);

  useEffect(() => {
    setTicket(null); // suelta el canal en vivo del ticket anterior antes de cargar el nuevo
    setCargando(true);
    cargar();

    setCargandoIa(true);
    ticketApi
      .obtenerAnalisisIa(ticketId)
      .then(setAnalisisIa)
      // 404 = todavía no hay análisis (puede seguir en proceso o haber fallado). No es un error de UI.
      .catch(() => setAnalisisIa(null))
      .finally(() => setCargandoIa(false));

    // El historial del chat y los adjuntos los carga useTicketEnVivo al recibir el código del ticket.

    if (esAdmin) {
      usuarioApi.listarTecnicos().then(setTecnicos).catch(() => setTecnicos([]));
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [ticketId, esAdmin, cargar]);

  const subirArchivo = async (archivo: File) => {
    setSubiendoArchivo(true);
    try {
      vivo.agregarAdjunto(await adjuntoApi.subir(ticketId, archivo));
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo subir el archivo.'));
    } finally {
      setSubiendoArchivo(false);
    }
  };

  const comentar = async (mensaje: string) => {
    try {
      vivo.agregarComentario(await ticketApi.comentar(ticketId, mensaje));
      return true;
    } catch {
      setError('No se pudo agregar el comentario.');
      return false;
    }
  };

  const reanalizar = async () => {
    setCargandoIa(true);
    try {
      setAnalisisIa(await ticketApi.reanalizarIa(ticketId));
      cargar(); // el ticket puede haber cambiado de categoría/prioridad
    } catch {
      setError('No se pudo re-analizar el ticket con la IA.');
    } finally {
      setCargandoIa(false);
    }
  };

  const darFeedbackIa = (feedback: 'ACEPTADO' | 'CORREGIDO') =>
    ticketApi
      .enviarFeedbackIa(ticketId, feedback)
      .then(setAnalisisIa)
      .catch(() => setError('No se pudo registrar el feedback.'));

  const asignar = () => {
    if (!tecnicoId) return;
    ticketApi
      .asignarTecnico(ticketId, Number(tecnicoId))
      .then((t) => {
        actualizarTicket(t);
        setMensajeExito('Técnico asignado correctamente.');
      })
      .catch((err) => setError(mensajeDeError(err, 'No se pudo asignar el técnico.')));
  };

  const tomarTicket = () =>
    ticketApi
      .tomar(ticketId)
      .then((t) => {
        actualizarTicket(t);
        setMensajeExito('Tomaste este ticket. La IA ya no responderá automáticamente.');
      })
      .catch((err) => setError(mensajeDeError(err, 'No se pudo tomar el ticket.')));

  // Solo los estados válidos desde el actual. Si el ticket cambió en vivo y la opción elegida
  // ya no aplica, se usa la primera válida.
  const permitidos = ticket ? TRANSICIONES[ticket.estado] : [];
  const estadoElegido: EstadoTicket | undefined = permitidos.includes(nuevoEstado) ? nuevoEstado : permitidos[0];
  const requiereSolucion = estadoElegido === 'RESUELTO' || estadoElegido === 'CERRADO';
  const cerrado = ticket?.estado === 'CERRADO';

  const cambiarEstado = () => {
    if (!estadoElegido) return;
    setError(null);
    ticketApi
      // La solución solo se envía si el estado la pide (el backend la guarda en el chat).
      .cambiarEstado(ticketId, {
        nuevoEstado: estadoElegido,
        comentarioSolucion: requiereSolucion ? comentarioSolucion || undefined : undefined,
      })
      .then((t) => {
        actualizarTicket(t);
        setComentarioSolucion('');
        setMensajeExito('Estado actualizado.');
      })
      .catch((err) =>
        setError(mensajeDeError(err, 'No se pudo cambiar el estado. Revisa si falta documentar la solución.'))
      );
  };

  const confianza = (analisisIa?.confianza ?? 0) * 100;

  return (
    <>
      <Link to="/tickets" className="btn btn-sm btn-outline-secondary mb-3">
        <i className="bi bi-arrow-left me-1"></i>Volver a la bandeja
      </Link>

      {cargando ? (
        <p className="text-muted">Cargando...</p>
      ) : !ticket ? (
        error && <Alerta tipo="danger">{error}</Alerta>
      ) : (
        <>
          {mensajeExito && <Alerta tipo="success">{mensajeExito}</Alerta>}
          {error && <Alerta tipo="danger">{error}</Alerta>}

          <div className="row g-3">
            {/* Columna principal: ticket + conversación */}
            <div className="col-lg-7">
              <div className="sh-card p-4 mb-3">
                <div className="d-flex justify-content-between align-items-start gap-3 mb-2">
                  <h4 className="fw-bold mb-0">{ticket.titulo}</h4>
                  <div className="d-flex flex-column align-items-end gap-1">
                    <EstadoBadge estado={ticket.estado} />
                    {ticket.vencido && (
                      <span className="badge bg-danger-subtle text-danger"><i className="bi bi-alarm"></i> SLA vencido</span>
                    )}
                  </div>
                </div>
                <p className="text-muted mb-3">{ticket.descripcion}</p>

                <div className="d-flex flex-wrap gap-2 mb-1">
                  <span className="sh-chip"><i className="bi bi-tag"></i>{ticket.categoria || 'Sin categoría'}</span>
                  <PrioridadChip prioridad={ticket.prioridad} icono />
                  <span className="sh-chip"><i className="bi bi-person-gear"></i>{ticket.tecnicoAsignado || 'Sin asignar'}</span>
                  <span className="sh-chip"><i className="bi bi-hash"></i>{ticket.codigoSeguimiento}</span>
                  {ticket.slaVencimiento && (
                    <span className="sh-chip">
                      <i className="bi bi-clock-history"></i>Vence: {formatearFecha(ticket.slaVencimiento, 'short')}
                    </span>
                  )}
                </div>
              </div>

              <div className="sh-card p-4">
                <div className="d-flex justify-content-between align-items-center mb-3">
                  <h6 className="fw-bold mb-0"><i className="bi bi-chat-dots me-1"></i>Conversación</h6>
                  {!ticket.tecnicoAsignado && (
                    <span className="small text-muted"><i className="bi bi-robot me-1"></i>La IA está respondiendo</span>
                  )}
                </div>

                <ChatThread
                  comentarios={vivo.comentarios}
                  enVivo={vivo.enVivo}
                  vista="tecnico"
                  vacio="Todavía no hay mensajes en este ticket."
                />

                {!ticket.tecnicoAsignado && !cerrado && (
                  <button className="btn btn-outline-primary btn-sm mb-3" onClick={tomarTicket}>
                    <i className="bi bi-hand-index-thumb me-1"></i>Tomar este ticket
                  </button>
                )}

                <AdjuntosLista adjuntos={vivo.adjuntos} />

                <ChatInput
                  placeholder="Escribe un comentario para el solicitante..."
                  subiendoArchivo={subiendoArchivo}
                  onEnviar={comentar}
                  onArchivo={subirArchivo}
                />
              </div>
            </div>

            {/* Columna lateral: IA + acciones */}
            <div className="col-lg-5">
              <div className="sh-card p-4 mb-3 sh-ia-panel">
                <div className="d-flex align-items-center gap-2 mb-3">
                  <div className="sh-icon-badge" style={{ width: '2.25rem', height: '2.25rem', fontSize: '1rem' }}>
                    <i className="bi bi-stars"></i>
                  </div>
                  <h6 className="fw-bold mb-0">Sugerencia de la IA</h6>
                </div>

                {cargandoIa ? (
                  <p className="text-muted small mb-0">
                    <span className="spinner-border spinner-border-sm me-2"></span>Analizando ticket...
                  </p>
                ) : analisisIa ? (
                  <>
                    <div className="row row-cols-2 g-2 mb-3">
                      <div className="col">
                        <div className="sh-ia-stat">
                          <span className="sh-ia-stat-label">Categoría</span>
                          <span className="sh-ia-stat-value">{analisisIa.categoriaSugerida || '—'}</span>
                        </div>
                      </div>
                      <div className="col">
                        <div className="sh-ia-stat">
                          <span className="sh-ia-stat-label">Prioridad</span>
                          <span className="sh-ia-stat-value">{analisisIa.prioridadSugerida || '—'}</span>
                        </div>
                      </div>
                    </div>

                    <p className="small text-muted mb-2">{analisisIa.resumen}</p>

                    <div className="d-flex align-items-center gap-2 mb-3">
                      <div className="progress flex-grow-1" style={{ height: 6 }}>
                        <div className="progress-bar bg-primary" style={{ width: `${confianza}%` }}></div>
                      </div>
                      <span className="small text-muted">{confianza.toFixed(0)}% confianza</span>
                    </div>

                    {analisisIa.feedbackTecnico === 'PENDIENTE' ? (
                      <div className="d-flex gap-2">
                        <button className="btn btn-sm btn-outline-success flex-fill" onClick={() => darFeedbackIa('ACEPTADO')}>
                          <i className="bi bi-hand-thumbs-up me-1"></i>Aceptar
                        </button>
                        <button className="btn btn-sm btn-outline-secondary flex-fill" onClick={() => darFeedbackIa('CORREGIDO')}>
                          <i className="bi bi-pencil me-1"></i>Corregir
                        </button>
                      </div>
                    ) : (
                      <span className={`badge ${analisisIa.feedbackTecnico === 'ACEPTADO' ? 'bg-success' : 'bg-secondary'}`}>
                        <i className="bi bi-check2 me-1"></i>
                        {analisisIa.feedbackTecnico === 'ACEPTADO' ? 'Sugerencia aceptada' : 'Marcada como corregida'}
                      </span>
                    )}
                  </>
                ) : (
                  <>
                    <p className="small text-muted mb-2">
                      El análisis de IA aún no está disponible para este ticket (puede seguir en proceso o haber
                      fallado).
                    </p>
                    <button className="btn btn-sm btn-outline-primary" onClick={reanalizar}>
                      <i className="bi bi-arrow-clockwise me-1"></i>Analizar ahora
                    </button>
                  </>
                )}
              </div>

              {esAdmin && !cerrado && (
                <div className="sh-card p-4 mb-3">
                  <h6 className="fw-bold mb-2"><i className="bi bi-person-plus me-1"></i>Asignar técnico</h6>
                  {tecnicos.length === 0 ? (
                    <p className="text-muted small mb-0">No hay técnicos registrados todavía.</p>
                  ) : (
                    <div className="input-group input-group-sm">
                      <select className="form-select" value={tecnicoId} onChange={(e) => setTecnicoId(e.target.value)}>
                        <option value="">Selecciona un técnico</option>
                        {tecnicos.map((t) => (
                          <option key={t.id} value={t.id}>{t.nombre}</option>
                        ))}
                      </select>
                      <button className="btn btn-outline-primary" onClick={asignar}>Asignar</button>
                    </div>
                  )}
                </div>
              )}

              <div className="sh-card p-4">
                <h6 className="fw-bold mb-2"><i className="bi bi-arrow-repeat me-1"></i>Cambiar estado</h6>
                {cerrado ? (
                  <p className="text-muted small mb-0">
                    <i className="bi bi-lock me-1"></i>El ticket está cerrado: ya no se puede cambiar su estado.
                  </p>
                ) : (
                  <>
                    <select
                      className="form-select form-select-sm mb-2"
                      value={estadoElegido}
                      onChange={(e) => setNuevoEstado(e.target.value as EstadoTicket)}
                    >
                      {permitidos.map((estado) => (
                        <option key={estado} value={estado}>{etiquetaDestino(ticket.estado, estado)}</option>
                      ))}
                    </select>

                    {requiereSolucion && (
                      <textarea
                        className="form-control form-control-sm mb-2"
                        rows={3}
                        maxLength={5000}
                        placeholder="Describe la solución aplicada (obligatorio)"
                        value={comentarioSolucion}
                        onChange={(e) => setComentarioSolucion(e.target.value)}
                      ></textarea>
                    )}

                    <button className="btn btn-primary btn-sm w-100" onClick={cambiarEstado}>
                      Actualizar estado
                    </button>
                  </>
                )}
              </div>
            </div>
          </div>
        </>
      )}
    </>
  );
}

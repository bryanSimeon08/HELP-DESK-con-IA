import { useEffect, useState, type FormEvent } from 'react';
import { useSearchParams } from 'react-router-dom';
import { mensajeDeError } from '../api/http';
import { adjuntoApi, ticketApi } from '../api/services';
import type { Ticket } from '../api/types';
import { AdjuntosLista, ChatInput, ChatThread, useTicketEnVivo } from '../components/Chat';
import { Alerta, EstadoBadge, PrioridadChip } from '../components/TicketBadges';
import { formatearFecha } from '../utils/fechas';

export default function Seguimiento() {
  const [searchParams] = useSearchParams();
  const [codigo, setCodigo] = useState(searchParams.get('codigo') ?? '');
  const [cargando, setCargando] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [ticket, setTicket] = useState<Ticket | null>(null);
  const [enviando, setEnviando] = useState(false);
  const [subiendoArchivo, setSubiendoArchivo] = useState(false);

  // Chat, adjuntos y estado del ticket en vivo (si el técnico lo resuelve, aquí se ve al instante).
  const vivo = useTicketEnVivo(
    ticket?.codigoSeguimiento ?? null,
    async (codigoTicket) => {
      const [actual, comentarios, adjuntos] = await Promise.all([
        ticketApi.seguimiento(codigoTicket),
        ticketApi.listarComentariosPublico(codigoTicket),
        adjuntoApi.listarPorCodigo(codigoTicket),
      ]);
      return { ticket: actual, comentarios, adjuntos };
    },
    setTicket
  );

  const buscar = async (codigoBuscado: string) => {
    const limpio = codigoBuscado.trim();
    if (!limpio) return;
    setError(null);
    setTicket(null);
    setCargando(true);
    try {
      // El historial del chat y los adjuntos los carga useTicketEnVivo al recibir el código.
      setTicket(await ticketApi.seguimiento(limpio));
    } catch {
      setError('No encontramos ningún ticket con ese código.');
    } finally {
      setCargando(false);
    }
  };

  // Si llega ?codigo=... (por ejemplo desde "Ver seguimiento"), se busca de inmediato.
  useEffect(() => {
    const codigoUrl = searchParams.get('codigo');
    if (codigoUrl) buscar(codigoUrl);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const onSubmit = (e: FormEvent) => {
    e.preventDefault();
    buscar(codigo);
  };

  const enviarMensaje = async (mensaje: string) => {
    if (!ticket) return false;
    setEnviando(true);
    try {
      vivo.agregarComentario(await ticketApi.comentarPublico(ticket.codigoSeguimiento, mensaje));
      return true;
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo enviar el mensaje.'));
      return false;
    } finally {
      setEnviando(false);
    }
  };

  const subirArchivo = async (archivo: File) => {
    if (!ticket) return;
    setSubiendoArchivo(true);
    try {
      vivo.agregarAdjunto(await adjuntoApi.subirPorCodigo(ticket.codigoSeguimiento, archivo));
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo subir el archivo.'));
    } finally {
      setSubiendoArchivo(false);
    }
  };

  return (
    <div className="row justify-content-center">
      <div className="col-md-7">
        <div className="text-center mb-4">
          <h2 className="fw-bold mb-1">Seguimiento de mi ticket</h2>
          <p className="text-muted">Ingresa el código que recibiste al crear tu solicitud.</p>
        </div>

        <div className="sh-card p-4">
          <form className="d-flex gap-2 mb-3" onSubmit={onSubmit}>
            <div className="input-group">
              <span className="input-group-text bg-white"><i className="bi bi-hash"></i></span>
              <input
                className="form-control"
                placeholder="Pega aquí tu código de seguimiento"
                value={codigo}
                onChange={(e) => setCodigo(e.target.value)}
                required
              />
            </div>
            <button className="btn btn-primary px-4" type="submit" disabled={cargando}>
              {cargando ? <span className="spinner-border spinner-border-sm"></span> : <i className="bi bi-search"></i>}
            </button>
          </form>

          {error && <Alerta tipo="danger">{error}</Alerta>}

          {ticket && (
            <div className="border-top pt-3">
              <div className="d-flex justify-content-between align-items-start gap-3 mb-2">
                <h5 className="fw-bold mb-0">{ticket.titulo}</h5>
                <EstadoBadge estado={ticket.estado} />
              </div>
              <p className="text-muted">{ticket.descripcion}</p>

              <div className="d-flex flex-wrap gap-2 mb-3">
                <span className="sh-chip"><i className="bi bi-tag"></i>{ticket.categoria || 'Sin categoría'}</span>
                <PrioridadChip prioridad={ticket.prioridad} icono />
                <span className="sh-chip"><i className="bi bi-person-gear"></i>{ticket.tecnicoAsignado || 'Pendiente'}</span>
              </div>

              <p className="text-muted small mb-3">
                <i className="bi bi-clock-history me-1"></i>Creado el {formatearFecha(ticket.fechaCreacion, 'medium')}
              </p>

              <hr />

              <div className="d-flex justify-content-between align-items-center mb-2">
                <h6 className="fw-bold mb-0"><i className="bi bi-chat-dots me-1"></i>Conversación</h6>
                {!ticket.tecnicoAsignado && (
                  <span className="small text-muted"><i className="bi bi-robot me-1"></i>Te responde la IA</span>
                )}
              </div>

              <ChatThread
                comentarios={vivo.comentarios}
                enVivo={vivo.enVivo}
                vista="publico"
                vacio="Escríbenos si quieres agregar más detalles o hacer una pregunta."
              />

              <AdjuntosLista adjuntos={vivo.adjuntos} className="mb-2" />

              <ChatInput
                className="mb-4"
                placeholder="Escribe tu mensaje..."
                enviando={enviando}
                subiendoArchivo={subiendoArchivo}
                onEnviar={enviarMensaje}
                onArchivo={subirArchivo}
              />

              {(ticket.estado === 'RESUELTO' || ticket.estado === 'CERRADO') && (
                <CalificacionSatisfaccion ticket={ticket} onCalificado={setTicket} onError={setError} />
              )}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

interface CalificacionProps {
  ticket: Ticket;
  onCalificado: (t: Ticket) => void;
  onError: (mensaje: string) => void;
}

function CalificacionSatisfaccion({ ticket, onCalificado, onError }: CalificacionProps) {
  const [seleccion, setSeleccion] = useState(0);
  const [comentario, setComentario] = useState('');
  const [enviando, setEnviando] = useState(false);

  const enviar = async () => {
    if (seleccion === 0) return;
    setEnviando(true);
    try {
      onCalificado(await ticketApi.calificarSatisfaccion(ticket.codigoSeguimiento, seleccion, comentario || undefined));
    } catch {
      onError('No se pudo enviar tu calificación.');
    } finally {
      setEnviando(false);
    }
  };

  const yaCalificado = ticket.calificacionSatisfaccion;

  return (
    <div className="sh-card p-3 text-center" style={{ background: 'var(--sh-bg)' }}>
      {yaCalificado ? (
        <>
          <p className="fw-semibold mb-1">
            <i className="bi bi-check-circle-fill text-success me-1"></i>¡Gracias por tu calificación!
          </p>
          <Estrellas valor={yaCalificado} />
        </>
      ) : (
        <>
          <p className="fw-semibold mb-2">¿Cómo calificarías la atención recibida?</p>
          <Estrellas valor={seleccion} onElegir={setSeleccion} className="mb-2" />
          {seleccion > 0 && (
            <div className="d-flex gap-2 justify-content-center">
              <input
                className="form-control form-control-sm"
                style={{ maxWidth: '20rem' }}
                maxLength={1000}
                placeholder="Cuéntanos más (opcional)"
                value={comentario}
                onChange={(e) => setComentario(e.target.value)}
              />
              <button className="btn btn-primary btn-sm" onClick={enviar} disabled={enviando}>
                Enviar
              </button>
            </div>
          )}
        </>
      )}
    </div>
  );
}

function Estrellas({ valor, onElegir, className = '' }: { valor: number; onElegir?: (n: number) => void; className?: string }) {
  return (
    <div className={`sh-estrellas ${onElegir ? '' : 'sh-estrellas-fijas'} ${className}`}>
      {[1, 2, 3, 4, 5].map((n) => (
        <i
          key={n}
          className={`bi ${n <= valor ? 'bi-star-fill' : 'bi-star'}`}
          onClick={onElegir ? () => onElegir(n) : undefined}
        ></i>
      ))}
    </div>
  );
}

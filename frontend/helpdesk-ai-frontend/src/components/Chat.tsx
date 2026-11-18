import { useEffect, useRef, useState, type ChangeEvent } from 'react';
import { chatSocket } from '../api/chatSocket';
import type { Adjunto, AutorTipo, Comentario, Ticket } from '../api/types';

/** Une dos listas sin repetir (por id) y en orden de creación (los id son crecientes). */
function unir<T extends { id: number }>(lista: T[], nuevos: T[]): T[] {
  const porId = new Map(lista.map((x) => [x.id, x]));
  nuevos.forEach((x) => porId.set(x.id, x));
  return [...porId.values()].sort((a, b) => a.id - b.id);
}

/** Lo que una página sabe pedir por REST de un ticket (endpoints del personal o públicos). */
export interface TicketCompleto {
  ticket: Ticket;
  comentarios: Comentario[];
  adjuntos: Adjunto[];
}
export type CargarTicket = (codigoSeguimiento: string) => Promise<TicketCompleto>;

/**
 * Estado en vivo de un ticket: comentarios, adjuntos y el propio ticket. Lo usan tanto el
 * detalle del técnico como el seguimiento público. Se identifica el ticket por su código
 * de seguimiento (el canal que el backend permite escuchar).
 *
 *  - Carga el historial por REST y luego suma lo que llega por WebSocket.
 *  - Cuando el ticket cambia (estado, técnico, prioridad, SLA, calificación) llama a
 *    `alCambiarTicket`, así la página se actualiza sin recargar.
 *  - Si la conexión se corta, `enVivo` pasa a false; al volver, se re-suscribe (chatSocket)
 *    y se recarga todo para recuperar lo que cambió mientras tanto.
 */
export function useTicketEnVivo(
  codigoSeguimiento: string | null,
  cargarTicket: CargarTicket,
  alCambiarTicket: (ticket: Ticket) => void
) {
  const [comentarios, setComentarios] = useState<Comentario[]>([]);
  const [adjuntos, setAdjuntos] = useState<Adjunto[]>([]);
  const [enVivo, setEnVivo] = useState(true);

  // La página pasa funciones nuevas en cada render: se guardan las últimas sin re-suscribirse.
  const cargarRef = useRef(cargarTicket);
  const alCambiarRef = useRef(alCambiarTicket);
  useEffect(() => {
    cargarRef.current = cargarTicket;
    alCambiarRef.current = alCambiarTicket;
  });

  const agregarComentario = (c: Comentario) => setComentarios((lista) => unir(lista, [c]));
  const agregarAdjunto = (a: Adjunto) => setAdjuntos((lista) => unir(lista, [a]));

  useEffect(() => {
    if (codigoSeguimiento === null) return;

    let activo = true;
    let huboCorte = false;
    const recargar = (incluirTicket: boolean) =>
      cargarRef.current(codigoSeguimiento)
        .then(({ ticket, comentarios: c, adjuntos: a }) => {
          if (!activo) return;
          setComentarios((lista) => unir(lista, c));
          setAdjuntos((lista) => unir(lista, a));
          if (incluirTicket) alCambiarRef.current(ticket);
        })
        .catch(() => {});

    const desuscripciones = [
      chatSocket.suscribir(codigoSeguimiento, agregarComentario),
      chatSocket.suscribirAdjuntos(codigoSeguimiento, agregarAdjunto),
      chatSocket.suscribirTicket(codigoSeguimiento, (ticket) => {
        if (activo) alCambiarRef.current(ticket);
      }),
      chatSocket.alCambiarConexion((conectado) => {
        setEnVivo(conectado);
        if (!conectado) huboCorte = true;
        else if (huboCorte) {
          huboCorte = false;
          recargar(true); // lo que llegó o cambió mientras no había conexión
        }
      }),
    ];
    recargar(false); // historial inicial (el ticket ya lo tiene la página)

    return () => {
      activo = false;
      desuscripciones.forEach((desuscribir) => desuscribir());
      setComentarios([]);
      setAdjuntos([]);
      setEnVivo(true);
    };
  }, [codigoSeguimiento]);

  return { comentarios, adjuntos, enVivo, agregarComentario, agregarAdjunto };
}

const ETIQUETAS: Record<'tecnico' | 'publico', Record<AutorTipo, string>> = {
  tecnico: { IA: 'Asistente IA', TECNICO: 'Técnico', SOLICITANTE: 'Solicitante' },
  publico: { IA: 'Asistente IA', TECNICO: 'Técnico de soporte', SOLICITANTE: 'Tú' },
};

const ICONOS: Record<AutorTipo, string> = {
  IA: 'bi-stars',
  TECNICO: 'bi-person-gear',
  SOLICITANTE: 'bi-person',
};

const CLASE_MSG: Record<AutorTipo, string> = {
  IA: 'sh-chat-msg-ia',
  TECNICO: 'sh-chat-msg-tecnico',
  SOLICITANTE: 'sh-chat-msg-solicitante',
};

interface ChatThreadProps {
  comentarios: Comentario[];
  vista: 'tecnico' | 'publico';
  vacio: string;
  /** false mientras la conexión en vivo está cortada (se muestra un aviso). */
  enVivo?: boolean;
}

export function ChatThread({ comentarios, vista, vacio, enVivo = true }: ChatThreadProps) {
  const hiloRef = useRef<HTMLDivElement>(null);

  // Mantiene visible el último mensaje sin mover el resto de la página.
  useEffect(() => {
    const hilo = hiloRef.current;
    if (hilo) hilo.scrollTop = hilo.scrollHeight;
  }, [comentarios.length]);

  return (
    <div className="sh-chat-thread" ref={hiloRef}>
      {!enVivo && (
        <p className="small text-warning-emphasis bg-warning-subtle rounded px-2 py-1 mb-2" role="status">
          <span className="spinner-border spinner-border-sm me-2"></span>
          Sin conexión en vivo. Reconectando… los mensajes nuevos aparecerán al volver.
        </p>
      )}
      {comentarios.length === 0 && <p className="text-muted small mb-0">{vacio}</p>}
      {comentarios.map((c) => (
        <div key={c.id} className={`sh-chat-msg ${CLASE_MSG[c.autorTipo]}`}>
          <div className="sh-chat-msg-header">
            <i className={`bi ${ICONOS[c.autorTipo]}`}></i>
            <span>{ETIQUETAS[vista][c.autorTipo]}</span>
          </div>
          {c.mensaje}
        </div>
      ))}
    </div>
  );
}

const esImagen = (nombreArchivo: string) => /\.(jpe?g|png|webp|gif)$/i.test(nombreArchivo);

export function AdjuntosLista({ adjuntos, className = 'mb-3' }: { adjuntos: Adjunto[]; className?: string }) {
  if (adjuntos.length === 0) return null;
  return (
    <div className={`d-flex flex-wrap gap-2 ${className}`}>
      {adjuntos.map((a) => (
        <a key={a.id} href={a.url} target="_blank" rel="noopener" className="sh-adjunto-chip">
          {esImagen(a.nombreArchivo) ? (
            <img src={a.url} alt={a.nombreArchivo} />
          ) : (
            <i className="bi bi-file-earmark-pdf"></i>
          )}
          <span className="text-truncate">{a.nombreArchivo}</span>
        </a>
      ))}
    </div>
  );
}

interface ChatInputProps {
  placeholder: string;
  enviando?: boolean;
  subiendoArchivo: boolean;
  onEnviar: (mensaje: string) => Promise<boolean>;
  onArchivo: (archivo: File) => void;
  className?: string;
}

/** Caja de mensaje + botón de adjuntar. onEnviar devuelve true si hay que limpiar el texto. */
export function ChatInput({ placeholder, enviando = false, subiendoArchivo, onEnviar, onArchivo, className = '' }: ChatInputProps) {
  const [mensaje, setMensaje] = useState('');

  const enviar = async () => {
    if (!mensaje.trim() || enviando) return;
    if (await onEnviar(mensaje)) setMensaje('');
  };

  const alElegirArchivo = (e: ChangeEvent<HTMLInputElement>) => {
    const archivo = e.target.files?.[0];
    if (archivo) onArchivo(archivo);
    e.target.value = '';
  };

  return (
    <div className={`d-flex gap-2 ${className}`}>
      <label className={`btn btn-outline-secondary mb-0${subiendoArchivo ? ' disabled' : ''}`}>
        {subiendoArchivo ? <span className="spinner-border spinner-border-sm"></span> : <i className="bi bi-paperclip"></i>}
        <input type="file" hidden accept="image/*,.pdf" onChange={alElegirArchivo} disabled={subiendoArchivo} />
      </label>
      <input
        className="form-control"
        placeholder={placeholder}
        maxLength={2000}
        value={mensaje}
        onChange={(e) => setMensaje(e.target.value)}
        onKeyUp={(e) => e.key === 'Enter' && enviar()}
        disabled={enviando}
      />
      <button className="btn btn-primary" onClick={enviar} disabled={enviando}>
        <i className="bi bi-send"></i>
      </button>
    </div>
  );
}

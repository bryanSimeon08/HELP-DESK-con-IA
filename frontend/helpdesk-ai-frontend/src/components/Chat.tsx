import { useEffect, useRef, useState, type ChangeEvent } from 'react';
import { chatSocket } from '../api/chatSocket';
import type { Adjunto, AutorTipo, Comentario } from '../api/types';

/**
 * Estado en vivo de un ticket: comentarios y adjuntos que llegan por WebSocket.
 * Lo usan tanto el detalle del técnico como el seguimiento público. Se identifica
 * el ticket por su código de seguimiento (el canal que el backend permite escuchar).
 */
export function useTicketEnVivo(codigoSeguimiento: string | null) {
  const [comentarios, setComentarios] = useState<Comentario[]>([]);
  const [adjuntos, setAdjuntos] = useState<Adjunto[]>([]);

  const agregarComentario = (c: Comentario) =>
    setComentarios((lista) => (lista.some((x) => x.id === c.id) ? lista : [...lista, c]));
  const agregarAdjunto = (a: Adjunto) =>
    setAdjuntos((lista) => (lista.some((x) => x.id === a.id) ? lista : [...lista, a]));

  useEffect(() => {
    if (codigoSeguimiento === null) return;

    let activo = true;
    const desuscripciones: (() => void)[] = [];
    const registrar = (p: Promise<() => void>) =>
      p.then((desuscribir) => (activo ? desuscripciones.push(desuscribir) : desuscribir())).catch(() => {});

    registrar(chatSocket.suscribir(codigoSeguimiento, agregarComentario));
    registrar(chatSocket.suscribirAdjuntos(codigoSeguimiento, agregarAdjunto));

    // Las listas se vacían al dejar este ticket (no al llegar a uno nuevo): así no se
    // borra el historial que la página ya cargó por REST mientras llegaba el código.
    return () => {
      activo = false;
      desuscripciones.forEach((d) => d());
      setComentarios([]);
      setAdjuntos([]);
    };
  }, [codigoSeguimiento]);

  return { comentarios, setComentarios, adjuntos, setAdjuntos, agregarComentario, agregarAdjunto };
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
}

export function ChatThread({ comentarios, vista, vacio }: ChatThreadProps) {
  const hiloRef = useRef<HTMLDivElement>(null);

  // Mantiene visible el último mensaje sin mover el resto de la página.
  useEffect(() => {
    const hilo = hiloRef.current;
    if (hilo) hilo.scrollTop = hilo.scrollHeight;
  }, [comentarios.length]);

  return (
    <div className="sh-chat-thread" ref={hiloRef}>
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

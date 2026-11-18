import { Client, type IMessage, type StompSubscription } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { API_URL } from './http';
import type { Adjunto, Comentario, Ticket } from './types';

/**
 * Conexión STOMP/SockJS compartida a /ws. Cada ticket se suscribe a sus
 * propios /topic/seguimiento/{código} (comentarios) y
 * /topic/seguimiento/{código}/adjuntos (archivos) — así el solicitante (sin
 * login) y el técnico ven todo en vivo, sin recargar la página.
 *
 * Se usa el código de seguimiento (secreto) y no el id numérico del ticket:
 * el backend rechaza cualquier otra suscripción.
 *
 * Reconexión: si la conexión se corta (wifi, backend reiniciado, laptop
 * suspendida), stompjs vuelve a conectar solo cada 4 s, pero NO restaura las
 * suscripciones. Por eso se guardan aquí y se vuelven a crear en cada conexión.
 * Lo que llegó mientras no había conexión se recupera por REST (ver
 * alCambiarConexion y useTicketEnVivo).
 */
interface Suscripcion {
  topic: string;
  alRecibir: (mensaje: IMessage) => void;
  enServidor?: StompSubscription;
}

const suscripciones = new Set<Suscripcion>();
const oyentesConexion = new Set<(conectado: boolean) => void>();
let client: Client | null = null;

function obtenerCliente(): Client {
  if (client) return client;

  const wsUrl = API_URL.replace(/\/api$/, '') + '/ws';
  const nuevo = new Client({
    webSocketFactory: () => new SockJS(wsUrl),
    reconnectDelay: 4000,
    onConnect: () => {
      suscripciones.forEach(suscribirEnServidor);
      oyentesConexion.forEach((oyente) => oyente(true));
    },
    // Se dispara en cada corte y en cada intento de conexión fallido.
    onWebSocketClose: () => {
      suscripciones.forEach((s) => (s.enServidor = undefined));
      oyentesConexion.forEach((oyente) => oyente(false));
    },
  });
  nuevo.activate();
  client = nuevo;
  return nuevo;
}

function suscribirEnServidor(s: Suscripcion) {
  s.enServidor = client!.subscribe(s.topic, s.alRecibir);
}

/** Se suscribe ahora (o en cuanto haya conexión) y se mantiene tras cada reconexión. */
function suscribirA<T>(topic: string, alRecibir: (dato: T) => void): () => void {
  const suscripcion: Suscripcion = { topic, alRecibir: (m) => alRecibir(JSON.parse(m.body) as T) };
  suscripciones.add(suscripcion);

  const cliente = obtenerCliente();
  if (cliente.connected) suscribirEnServidor(suscripcion);

  return () => {
    suscripciones.delete(suscripcion);
    if (cliente.connected) suscripcion.enServidor?.unsubscribe();
  };
}

export const chatSocket = {
  suscribir: (codigoSeguimiento: string, alRecibir: (comentario: Comentario) => void) =>
    suscribirA<Comentario>(`/topic/seguimiento/${codigoSeguimiento}`, alRecibir),
  suscribirAdjuntos: (codigoSeguimiento: string, alRecibir: (adjunto: Adjunto) => void) =>
    suscribirA<Adjunto>(`/topic/seguimiento/${codigoSeguimiento}/adjuntos`, alRecibir),
  /** El ticket completo cada vez que cambia su estado, técnico, prioridad, SLA o calificación. */
  suscribirTicket: (codigoSeguimiento: string, alRecibir: (ticket: Ticket) => void) =>
    suscribirA<Ticket>(`/topic/seguimiento/${codigoSeguimiento}/ticket`, alRecibir),

  /** Avisa cada vez que la conexión se establece (true) o se corta (false). Devuelve cómo dejar de escuchar. */
  alCambiarConexion: (oyente: (conectado: boolean) => void): (() => void) => {
    oyentesConexion.add(oyente);
    return () => {
      oyentesConexion.delete(oyente);
    };
  },
};

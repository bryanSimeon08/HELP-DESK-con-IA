import { Client, type IMessage } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { API_URL } from './http';
import type { Adjunto, Comentario } from './types';

/**
 * Conexión STOMP/SockJS compartida a /ws. Cada ticket se suscribe a sus
 * propios /topic/tickets/{id} (comentarios) y /topic/tickets/{id}/adjuntos
 * (archivos) — así el solicitante (sin login) y el técnico ven todo en vivo,
 * sin recargar la página.
 */
let client: Client | null = null;
let conectando: Promise<void> | null = null;

function conectar(): Promise<void> {
  if (client?.connected) return Promise.resolve();
  if (conectando) return conectando;

  const wsUrl = API_URL.replace(/\/api$/, '') + '/ws';

  conectando = new Promise((resolve, reject) => {
    const nuevo = new Client({
      webSocketFactory: () => new SockJS(wsUrl),
      reconnectDelay: 4000,
      onConnect: () => resolve(),
      onStompError: (frame) => reject(frame),
    });
    nuevo.activate();
    client = nuevo;
  });

  return conectando;
}

async function suscribirA<T>(topic: string, alRecibir: (dato: T) => void): Promise<() => void> {
  await conectar();
  const subscription = client!.subscribe(topic, (mensaje: IMessage) => {
    alRecibir(JSON.parse(mensaje.body) as T);
  });
  return () => subscription.unsubscribe();
}

export const chatSocket = {
  suscribir: (ticketId: number, alRecibir: (comentario: Comentario) => void) =>
    suscribirA<Comentario>(`/topic/tickets/${ticketId}`, alRecibir),
  suscribirAdjuntos: (ticketId: number, alRecibir: (adjunto: Adjunto) => void) =>
    suscribirA<Adjunto>(`/topic/tickets/${ticketId}/adjuntos`, alRecibir),
};

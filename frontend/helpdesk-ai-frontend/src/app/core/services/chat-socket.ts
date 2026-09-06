import { Service } from '@angular/core';
import { Client, IMessage, StompSubscription } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { environment } from '../../../environments/environment';
import { Comentario } from './ticket';

/**
 * Conexión STOMP/SockJS compartida a /ws. Cada ticket se suscribe a su propio
 * /topic/tickets/{id} — así el solicitante (sin login) y el técnico ven los
 * mensajes nuevos sin recargar la página.
 */
@Service()
export class ChatSocket {
  private client: Client | null = null;
  private conectando: Promise<void> | null = null;

  private conectar(): Promise<void> {
    if (this.client?.connected) {
      return Promise.resolve();
    }
    if (this.conectando) {
      return this.conectando;
    }

    const wsUrl = environment.apiUrl.replace(/\/api$/, '') + '/ws';

    this.conectando = new Promise((resolve, reject) => {
      const client = new Client({
        webSocketFactory: () => new SockJS(wsUrl),
        reconnectDelay: 4000,
        onConnect: () => resolve(),
        onStompError: (frame) => reject(frame),
      });
      client.activate();
      this.client = client;
    });

    return this.conectando;
  }

  async suscribir(ticketId: number, alRecibir: (comentario: Comentario) => void): Promise<() => void> {
    await this.conectar();
    const subscription: StompSubscription = this.client!.subscribe(
      `/topic/tickets/${ticketId}`,
      (mensaje: IMessage) => {
        alRecibir(JSON.parse(mensaje.body) as Comentario);
      }
    );
    return () => subscription.unsubscribe();
  }
}

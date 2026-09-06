import { Service } from '@angular/core';
import { Client, IMessage, StompSubscription } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { environment } from '../../../environments/environment';
import { Comentario } from './ticket';
import { Adjunto } from './adjunto';

/**
 * Conexión STOMP/SockJS compartida a /ws. Cada ticket se suscribe a sus
 * propios /topic/tickets/{id} (comentarios) y /topic/tickets/{id}/adjuntos
 * (archivos) — así el solicitante (sin login) y el técnico ven todo en vivo,
 * sin recargar la página.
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

  private async suscribirA<T>(topic: string, alRecibir: (dato: T) => void): Promise<() => void> {
    await this.conectar();
    const subscription: StompSubscription = this.client!.subscribe(topic, (mensaje: IMessage) => {
      alRecibir(JSON.parse(mensaje.body) as T);
    });
    return () => subscription.unsubscribe();
  }

  suscribir(ticketId: number, alRecibir: (comentario: Comentario) => void): Promise<() => void> {
    return this.suscribirA<Comentario>(`/topic/tickets/${ticketId}`, alRecibir);
  }

  suscribirAdjuntos(ticketId: number, alRecibir: (adjunto: Adjunto) => void): Promise<() => void> {
    return this.suscribirA<Adjunto>(`/topic/tickets/${ticketId}/adjuntos`, alRecibir);
  }
}

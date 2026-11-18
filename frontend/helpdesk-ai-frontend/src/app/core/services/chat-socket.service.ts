import { Injectable, signal } from '@angular/core';
import { Client, IMessage, StompSubscription } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { environment } from '../../../environments/environment';

interface Suscripcion {
  destino: string;
  alRecibir: (mensaje: IMessage) => void;
  enServidor?: StompSubscription;
}

/**
 * Conexión STOMP/SockJS compartida a /ws (una sola para toda la app).
 *
 * Los canales usan el código de seguimiento: /topic/seguimiento/{código}[/adjuntos|/ticket].
 * El backend rechaza cualquier otra suscripción y no deja que el navegador publique.
 *
 * Reconexión: si la conexión se corta (wifi, backend reiniciado, laptop suspendida), stompjs
 * vuelve a conectar solo cada 4 s, pero NO restaura las suscripciones: por eso se guardan
 * aquí y se vuelven a crear en cada conexión.
 */
@Injectable({ providedIn: 'root' })
export class ChatSocketService {
  private readonly suscripciones = new Set<Suscripcion>();
  private readonly oyentes = new Set<(conectado: boolean) => void>();
  private cliente: Client | null = null;

  /** true mientras hay conexión en vivo. */
  readonly conectado = signal(false);

  /** Se suscribe ahora (o en cuanto haya conexión) y se mantiene tras cada reconexión. */
  suscribir<T>(destino: string, alRecibir: (dato: T) => void): () => void {
    const suscripcion: Suscripcion = { destino, alRecibir: (m) => alRecibir(JSON.parse(m.body) as T) };
    this.suscripciones.add(suscripcion);

    const cliente = this.obtenerCliente();
    if (cliente.connected) {
      this.suscribirEnServidor(suscripcion);
    }
    return () => {
      this.suscripciones.delete(suscripcion);
      if (cliente.connected) {
        suscripcion.enServidor?.unsubscribe();
      }
    };
  }

  /** Avisa cada vez que la conexión se establece (true) o se corta (false). */
  alCambiarConexion(oyente: (conectado: boolean) => void): () => void {
    this.oyentes.add(oyente);
    return () => this.oyentes.delete(oyente);
  }

  private obtenerCliente(): Client {
    if (this.cliente) {
      return this.cliente;
    }
    const urlWs = environment.apiUrl.replace(/\/api$/, '') + '/ws';
    const cliente = new Client({
      webSocketFactory: () => new SockJS(urlWs),
      reconnectDelay: 4000,
      onConnect: () => {
        this.suscripciones.forEach((s) => this.suscribirEnServidor(s));
        this.avisar(true);
      },
      // Se dispara en cada corte y en cada intento de conexión fallido.
      onWebSocketClose: () => {
        this.suscripciones.forEach((s) => (s.enServidor = undefined));
        this.avisar(false);
      },
    });
    cliente.activate();
    this.cliente = cliente;
    return cliente;
  }

  private suscribirEnServidor(suscripcion: Suscripcion): void {
    suscripcion.enServidor = this.cliente!.subscribe(suscripcion.destino, suscripcion.alRecibir);
  }

  private avisar(conectado: boolean): void {
    this.conectado.set(conectado);
    this.oyentes.forEach((oyente) => oyente(conectado));
  }
}

import { DestroyRef, Injectable, inject, signal } from '@angular/core';
import { Observable, Subscription } from 'rxjs';
import { Adjunto, Comentario, Ticket } from '../models/ticket.model';
import { ChatSocketService } from './chat-socket.service';

/** Lo que una página sabe pedir por REST de un ticket (endpoints del personal o públicos). */
export interface TicketCompleto {
  ticket: Ticket;
  comentarios: Comentario[];
  adjuntos: Adjunto[];
}

/** Une dos listas sin repetir (por id) y en orden de creación (los id son crecientes). */
function unir<T extends { id: number }>(lista: T[], nuevos: T[]): T[] {
  const porId = new Map(lista.map((x) => [x.id, x]));
  nuevos.forEach((x) => porId.set(x.id, x));
  return [...porId.values()].sort((a, b) => a.id - b.id);
}

/**
 * Estado en vivo de UN ticket: comentarios, adjuntos y el propio ticket.
 *
 * No es un servicio global: cada página lo declara en `providers: [TicketEnVivo]`, así tiene
 * su propia instancia y se limpia sola al salir de la página (DestroyRef).
 *
 *  - Carga el historial por REST y luego suma lo que llega por WebSocket.
 *  - Si la conexión se corta, enVivo() pasa a false; al volver se recarga todo para recuperar
 *    lo que llegó o cambió mientras tanto.
 */
@Injectable()
export class TicketEnVivo {
  private readonly socket = inject(ChatSocketService);

  readonly comentarios = signal<Comentario[]>([]);
  readonly adjuntos = signal<Adjunto[]>([]);
  readonly enVivo = signal(true);

  private detenerActual: (() => void) | null = null;

  constructor() {
    inject(DestroyRef).onDestroy(() => this.detener());
  }

  /**
   * Empieza a seguir el ticket con ese código (y deja el que seguía antes).
   * @param cargar cómo pedir por REST el ticket con su historial
   * @param alCambiarTicket se llama cuando el ticket cambia (estado, técnico, prioridad...)
   */
  seguir(codigo: string, cargar: () => Observable<TicketCompleto>, alCambiarTicket: (ticket: Ticket) => void): void {
    this.detener();
    let activo = true;
    let huboCorte = false;
    const peticiones = new Subscription();

    const recargar = (incluirTicket: boolean) =>
      peticiones.add(
        cargar().subscribe({
          next: ({ ticket, comentarios, adjuntos }) => {
            if (!activo) return;
            this.comentarios.update((lista) => unir(lista, comentarios));
            this.adjuntos.update((lista) => unir(lista, adjuntos));
            if (incluirTicket) alCambiarTicket(ticket);
          },
          error: () => {},
        }),
      );

    const base = `/topic/seguimiento/${codigo}`;
    const desuscripciones = [
      this.socket.suscribir<Comentario>(base, (c) => this.agregarComentario(c)),
      this.socket.suscribir<Adjunto>(`${base}/adjuntos`, (a) => this.agregarAdjunto(a)),
      this.socket.suscribir<Ticket>(`${base}/ticket`, (t) => activo && alCambiarTicket(t)),
      this.socket.alCambiarConexion((conectado) => {
        this.enVivo.set(conectado);
        if (!conectado) {
          huboCorte = true;
        } else if (huboCorte) {
          huboCorte = false;
          recargar(true); // lo que llegó o cambió mientras no había conexión
        }
      }),
    ];
    recargar(false); // historial inicial (el ticket ya lo tiene la página)

    this.detenerActual = () => {
      activo = false;
      peticiones.unsubscribe();
      desuscripciones.forEach((desuscribir) => desuscribir());
      this.comentarios.set([]);
      this.adjuntos.set([]);
      this.enVivo.set(true);
    };
  }

  detener(): void {
    this.detenerActual?.();
    this.detenerActual = null;
  }

  agregarComentario(comentario: Comentario): void {
    this.comentarios.update((lista) => unir(lista, [comentario]));
  }

  agregarAdjunto(adjunto: Adjunto): void {
    this.adjuntos.update((lista) => unir(lista, [adjunto]));
  }
}

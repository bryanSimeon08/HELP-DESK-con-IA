import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { Comentario, Ticket, TicketService } from '../../../core/services/ticket';
import { ChatSocket } from '../../../core/services/chat-socket';

@Component({
  imports: [FormsModule, CommonModule],
  selector: 'app-seguimiento',
  styleUrl: './seguimiento.scss',
  templateUrl: './seguimiento.html',
})
export class Seguimiento implements OnInit, OnDestroy {
  private ticketService = inject(TicketService);
  private chatSocket = inject(ChatSocket);
  private route = inject(ActivatedRoute);

  codigo = '';
  cargando = signal(false);
  error = signal<string | null>(null);
  ticket = signal<Ticket | null>(null);
  comentarios = signal<Comentario[]>([]);
  nuevoMensaje = '';
  enviando = signal(false);

  private desuscribir: (() => void) | null = null;

  ngOnInit(): void {
    const codigoUrl = this.route.snapshot.queryParamMap.get('codigo');
    if (codigoUrl) {
      this.codigo = codigoUrl;
      this.buscar();
    }
  }

  ngOnDestroy(): void {
    this.desuscribir?.();
  }

  buscar(): void {
    this.error.set(null);
    this.ticket.set(null);
    this.comentarios.set([]);
    this.desuscribir?.();
    this.cargando.set(true);

    const codigo = this.codigo.trim();
    this.ticketService.seguimiento(codigo).subscribe({
      next: (ticket) => {
        this.cargando.set(false);
        this.ticket.set(ticket);
        this.cargarComentarios(codigo);
        this.suscribirChat(ticket.id);
      },
      error: () => {
        this.cargando.set(false);
        this.error.set('No encontramos ningún ticket con ese código.');
      },
    });
  }

  private cargarComentarios(codigo: string): void {
    this.ticketService.listarComentariosPublico(codigo).subscribe({
      next: (lista) => this.comentarios.set(lista),
      error: () => this.comentarios.set([]),
    });
  }

  private suscribirChat(ticketId: number): void {
    this.chatSocket.suscribir(ticketId, (comentario) => {
      this.agregarComentarioLocal(comentario);
    }).then((desuscribir) => (this.desuscribir = desuscribir));
  }

  private agregarComentarioLocal(comentario: Comentario): void {
    if (this.comentarios().some((c) => c.id === comentario.id)) return;
    this.comentarios.update((lista) => [...lista, comentario]);
  }

  enviarMensaje(): void {
    const t = this.ticket();
    if (!t || !this.nuevoMensaje.trim()) return;

    this.enviando.set(true);
    this.ticketService.comentarPublico(t.codigoSeguimiento, this.nuevoMensaje).subscribe({
      next: (creado) => {
        this.agregarComentarioLocal(creado);
        this.nuevoMensaje = '';
        this.enviando.set(false);
      },
      error: () => {
        this.enviando.set(false);
        this.error.set('No se pudo enviar el mensaje.');
      },
    });
  }
}

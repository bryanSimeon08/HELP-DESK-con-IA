import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { Comentario, Ticket, TicketService } from '../../../core/services/ticket';
import { ChatSocket } from '../../../core/services/chat-socket';
import { Adjunto, AdjuntoService } from '../../../core/services/adjunto';

@Component({
  imports: [FormsModule, CommonModule],
  selector: 'app-seguimiento',
  styleUrl: './seguimiento.scss',
  templateUrl: './seguimiento.html',
})
export class Seguimiento implements OnInit, OnDestroy {
  private ticketService = inject(TicketService);
  private chatSocket = inject(ChatSocket);
  private adjuntoService = inject(AdjuntoService);
  private route = inject(ActivatedRoute);

  codigo = '';
  cargando = signal(false);
  error = signal<string | null>(null);
  ticket = signal<Ticket | null>(null);
  comentarios = signal<Comentario[]>([]);
  adjuntos = signal<Adjunto[]>([]);
  subiendoArchivo = signal(false);
  nuevoMensaje = '';
  enviando = signal(false);

  calificacionSeleccionada = 0;
  comentarioSatisfaccion = '';
  enviandoCalificacion = signal(false);
  calificacionEnviada = signal(false);

  private desuscribir: (() => void) | null = null;
  private desuscribirAdjuntos: (() => void) | null = null;

  ngOnInit(): void {
    const codigoUrl = this.route.snapshot.queryParamMap.get('codigo');
    if (codigoUrl) {
      this.codigo = codigoUrl;
      this.buscar();
    }
  }

  ngOnDestroy(): void {
    this.desuscribir?.();
    this.desuscribirAdjuntos?.();
  }

  buscar(): void {
    this.error.set(null);
    this.ticket.set(null);
    this.comentarios.set([]);
    this.adjuntos.set([]);
    this.calificacionEnviada.set(false);
    this.desuscribir?.();
    this.desuscribirAdjuntos?.();
    this.cargando.set(true);

    const codigo = this.codigo.trim();
    this.ticketService.seguimiento(codigo).subscribe({
      next: (ticket) => {
        this.cargando.set(false);
        this.ticket.set(ticket);
        this.cargarComentarios(codigo);
        this.cargarAdjuntos(codigo);
        this.suscribirChat(ticket.id);
        this.suscribirAdjuntosSocket(ticket.id);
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

  private cargarAdjuntos(codigo: string): void {
    this.adjuntoService.listarPorCodigo(codigo).subscribe({
      next: (lista) => this.adjuntos.set(lista),
      error: () => this.adjuntos.set([]),
    });
  }

  private suscribirAdjuntosSocket(ticketId: number): void {
    this.chatSocket.suscribirAdjuntos(ticketId, (adjunto) => {
      this.agregarAdjuntoLocal(adjunto);
    }).then((desuscribir) => (this.desuscribirAdjuntos = desuscribir));
  }

  private agregarAdjuntoLocal(adjunto: Adjunto): void {
    if (this.adjuntos().some((a) => a.id === adjunto.id)) return;
    this.adjuntos.update((lista) => [...lista, adjunto]);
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

  esImagen(nombreArchivo: string): boolean {
    return /\.(jpe?g|png|webp|gif)$/i.test(nombreArchivo);
  }

  subirArchivo(event: Event): void {
    const t = this.ticket();
    const input = event.target as HTMLInputElement;
    const archivo = input.files?.[0];
    if (!t || !archivo) return;

    this.subiendoArchivo.set(true);
    this.adjuntoService.subirPorCodigo(t.codigoSeguimiento, archivo).subscribe({
      next: (creado) => {
        this.agregarAdjuntoLocal(creado);
        this.subiendoArchivo.set(false);
        input.value = '';
      },
      error: (err) => {
        this.subiendoArchivo.set(false);
        this.error.set(err?.error?.mensaje || 'No se pudo subir el archivo.');
        input.value = '';
      },
    });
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

  calificar(estrellas: number): void {
    this.calificacionSeleccionada = estrellas;
  }

  enviarCalificacion(): void {
    const t = this.ticket();
    if (!t || this.calificacionSeleccionada === 0) return;

    this.enviandoCalificacion.set(true);
    this.ticketService
      .calificarSatisfaccion(t.codigoSeguimiento, this.calificacionSeleccionada, this.comentarioSatisfaccion || undefined)
      .subscribe({
        next: (actualizado) => {
          this.ticket.set(actualizado);
          this.enviandoCalificacion.set(false);
          this.calificacionEnviada.set(true);
        },
        error: () => {
          this.enviandoCalificacion.set(false);
          this.error.set('No se pudo enviar tu calificación.');
        },
      });
  }
}

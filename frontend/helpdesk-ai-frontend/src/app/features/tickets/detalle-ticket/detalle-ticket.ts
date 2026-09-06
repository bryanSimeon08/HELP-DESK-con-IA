import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AnalisisIa, Comentario, EstadoTicket, Ticket, TicketService } from '../../../core/services/ticket';
import { Usuario, UsuarioService } from '../../../core/services/usuario';
import { Auth } from '../../../core/services/auth';
import { ChatSocket } from '../../../core/services/chat-socket';

@Component({
  imports: [CommonModule, FormsModule, RouterLink],
  selector: 'app-detalle-ticket',
  styleUrl: './detalle-ticket.scss',
  templateUrl: './detalle-ticket.html',
})
export class DetalleTicket implements OnInit, OnDestroy {
  private route = inject(ActivatedRoute);
  private ticketService = inject(TicketService);
  private usuarioService = inject(UsuarioService);
  private chatSocket = inject(ChatSocket);
  protected auth = inject(Auth);

  ticket = signal<Ticket | null>(null);
  analisisIa = signal<AnalisisIa | null>(null);
  tecnicos = signal<Usuario[]>([]);
  comentarios = signal<Comentario[]>([]);
  cargando = signal(true);
  cargandoIa = signal(true);
  error = signal<string | null>(null);
  mensajeExito = signal<string | null>(null);

  tecnicoId: number | null = null;
  nuevoEstado: EstadoTicket = 'EN_PROGRESO';
  comentarioSolucion = '';
  nuevoComentario = '';

  private ticketId!: number;
  private desuscribir: (() => void) | null = null;

  ngOnInit(): void {
    this.ticketId = Number(this.route.snapshot.paramMap.get('id'));
    this.cargar();
    this.cargarAnalisisIa();
    this.cargarComentarios();
    this.suscribirChat();

    if (this.auth.rol() === 'ADMIN') {
      this.usuarioService.listarTecnicos().subscribe({
        next: (tecnicos) => this.tecnicos.set(tecnicos),
        error: () => this.tecnicos.set([]),
      });
    }
  }

  ngOnDestroy(): void {
    this.desuscribir?.();
  }

  private cargar(): void {
    this.cargando.set(true);
    this.ticketService.obtener(this.ticketId).subscribe({
      next: (t) => {
        this.ticket.set(t);
        this.nuevoEstado = t.estado === 'NUEVO' ? 'EN_PROGRESO' : t.estado;
        this.cargando.set(false);
      },
      error: () => {
        this.error.set('No se pudo cargar el ticket.');
        this.cargando.set(false);
      },
    });
  }

  private cargarAnalisisIa(): void {
    this.cargandoIa.set(true);
    this.ticketService.obtenerAnalisisIa(this.ticketId).subscribe({
      next: (a) => {
        this.analisisIa.set(a);
        this.cargandoIa.set(false);
      },
      error: () => {
        // 404 = todavía no hay análisis (puede seguir en proceso o haber fallado). No es un error de UI.
        this.analisisIa.set(null);
        this.cargandoIa.set(false);
      },
    });
  }

  private cargarComentarios(): void {
    this.ticketService.listarComentarios(this.ticketId).subscribe({
      next: (lista) => this.comentarios.set(lista),
      error: () => this.comentarios.set([]),
    });
  }

  private suscribirChat(): void {
    this.chatSocket.suscribir(this.ticketId, (comentario) => {
      this.agregarComentarioLocal(comentario);
    }).then((desuscribir) => (this.desuscribir = desuscribir));
  }

  private agregarComentarioLocal(comentario: Comentario): void {
    if (this.comentarios().some((c) => c.id === comentario.id)) return;
    this.comentarios.update((lista) => [...lista, comentario]);
  }

  reanalizar(): void {
    this.cargandoIa.set(true);
    this.ticketService.reanalizarIa(this.ticketId).subscribe({
      next: (a) => {
        this.analisisIa.set(a);
        this.cargandoIa.set(false);
        this.cargar(); // el ticket puede haber cambiado de categoría/prioridad
      },
      error: () => {
        this.cargandoIa.set(false);
        this.error.set('No se pudo re-analizar el ticket con la IA.');
      },
    });
  }

  darFeedbackIa(feedback: 'ACEPTADO' | 'CORREGIDO'): void {
    this.ticketService.enviarFeedbackIa(this.ticketId, feedback).subscribe({
      next: (a) => this.analisisIa.set(a),
      error: () => this.error.set('No se pudo registrar el feedback.'),
    });
  }

  asignarme(): void {
    if (this.tecnicoId === null) return;

    this.ticketService.asignarTecnico(this.ticketId, { tecnicoId: this.tecnicoId }).subscribe({
      next: (actualizado) => {
        this.ticket.set(actualizado);
        this.mensajeExito.set('Técnico asignado correctamente.');
      },
      error: () => this.error.set('No se pudo asignar el técnico.'),
    });
  }

  tomarTicket(): void {
    this.ticketService.tomarTicket(this.ticketId).subscribe({
      next: (actualizado) => {
        this.ticket.set(actualizado);
        this.mensajeExito.set('Tomaste este ticket. La IA ya no responderá automáticamente.');
      },
      error: () => this.error.set('No se pudo tomar el ticket.'),
    });
  }

  cambiarEstado(): void {
    this.error.set(null);
    this.ticketService
      .cambiarEstado(this.ticketId, {
        nuevoEstado: this.nuevoEstado,
        comentarioSolucion: this.comentarioSolucion || undefined,
      })
      .subscribe({
        next: (actualizado) => {
          this.ticket.set(actualizado);
          this.mensajeExito.set('Estado actualizado.');
        },
        error: (err) => {
          this.error.set(
            err?.error?.mensaje || 'No se pudo cambiar el estado. Revisa si falta documentar la solución.'
          );
        },
      });
  }

  comentar(): void {
    if (!this.nuevoComentario.trim()) return;

    this.ticketService.comentar(this.ticketId, this.nuevoComentario).subscribe({
      next: (creado) => {
        this.agregarComentarioLocal(creado);
        this.nuevoComentario = '';
      },
      error: () => this.error.set('No se pudo agregar el comentario.'),
    });
  }
}

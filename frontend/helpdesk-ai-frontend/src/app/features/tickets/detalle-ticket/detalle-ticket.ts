import { HttpErrorResponse, httpResource } from '@angular/common/http';
import { Component, computed, effect, inject, input, numberAttribute, signal, untracked, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { AnalisisIa, EstadoTicket, TRANSICIONES, Ticket } from '../../../core/models/ticket.model';
import { Usuario } from '../../../core/models/usuario.model';
import { AdjuntoService } from '../../../core/services/adjunto.service';
import { UsuarioService } from '../../../core/services/administracion.service';
import { AuthService } from '../../../core/services/auth.service';
import { TicketEnVivo } from '../../../core/services/ticket-en-vivo';
import { TicketService } from '../../../core/services/ticket.service';
import { aplicarErroresDelServidor } from '../../../core/utils/errores-formulario';
import { mensajeError } from '../../../core/utils/mensaje-error';
import { noSoloEspaciosValidator } from '../../../core/validators/validadores';
import { Alerta } from '../../../shared/alerta/alerta';
import { CampoError } from '../../../shared/campo-error/campo-error';
import { AdjuntosLista } from '../../../shared/chat/adjuntos-lista';
import { ChatEntrada } from '../../../shared/chat/chat-entrada';
import { ChatHilo } from '../../../shared/chat/chat-hilo';
import { EstadoBadge } from '../../../shared/estado-badge/estado-badge';
import { FechaPipe } from '../../../shared/fecha.pipe';
import { Panel } from '../../../shared/panel/panel';
import { PrioridadChip } from '../../../shared/prioridad-chip/prioridad-chip';
import { PanelIa } from './panel-ia';

const NOMBRES_ESTADO: Record<EstadoTicket, string> = {
  NUEVO: 'Nuevo',
  EN_PROGRESO: 'En progreso',
  RESUELTO: 'Resuelto',
  CERRADO: 'Cerrado',
};

const MAX_SOLUCION = 5000;

/** Detalle de un ticket para el personal: conversación en vivo, IA, asignación y estado. */
@Component({
  selector: 'app-detalle-ticket',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    Alerta,
    CampoError,
    Panel,
    PanelIa,
    EstadoBadge,
    PrioridadChip,
    ChatHilo,
    ChatEntrada,
    AdjuntosLista,
    FechaPipe,
  ],
  providers: [TicketEnVivo],
  templateUrl: './detalle-ticket.html',
})
export class DetalleTicket {
  private readonly ticketsApi = inject(TicketService);
  private readonly adjuntosApi = inject(AdjuntoService);
  private readonly urlUsuarios = inject(UsuarioService).url;
  private readonly fb = inject(NonNullableFormBuilder);
  protected readonly auth = inject(AuthService);
  protected readonly vivo = inject(TicketEnVivo);

  /** :id de la ruta /tickets/:id, convertido a número (withComponentInputBinding). */
  readonly id = input.required({ transform: numberAttribute });

  protected readonly ticket = signal<Ticket | null>(null);
  protected readonly cargando = signal(true);
  protected readonly errorCarga = signal('');
  protected readonly analisis = signal<AnalisisIa | null>(null);
  protected readonly cargandoIa = signal(true);

  protected readonly exito = signal('');
  protected readonly error = signal('');
  protected readonly enviando = signal(false);
  protected readonly subiendo = signal(false);
  protected readonly asignando = signal(false);
  protected readonly guardandoEstado = signal(false);

  // Solo el administrador asigna: para un técnico la petición ni siquiera se hace (undefined = inactivo).
  private readonly tecnicosApi = httpResource<Usuario[]>(() =>
    this.auth.esAdmin() ? `${this.urlUsuarios}/tecnicos` : undefined,
  );
  protected readonly tecnicos = computed(() => (this.tecnicosApi.hasValue() ? this.tecnicosApi.value() : []));

  protected readonly cerrado = computed(() => this.ticket()?.estado === 'CERRADO');
  protected readonly permitidos = computed(() => {
    const ticket = this.ticket();
    return ticket ? TRANSICIONES[ticket.estado] : [];
  });

  protected readonly formAsignar = this.fb.group({
    tecnicoId: this.fb.control<number | null>(null, Validators.required),
  });

  protected readonly formEstado = this.fb.group({
    nuevoEstado: this.fb.control<EstadoTicket | null>(null, Validators.required),
    comentarioSolucion: ['', Validators.maxLength(MAX_SOLUCION)],
  });
  /** true si el estado elegido exige documentar la solución (validación condicional). */
  protected readonly requiereSolucion = signal(false);

  private readonly entrada = viewChild(ChatEntrada);

  constructor() {
    // Cada vez que cambia el :id (p. ej. de /tickets/3 a /tickets/7) se carga el ticket nuevo.
    effect(() => {
      const id = this.id();
      untracked(() => this.cargar(id));
    });

    // Validación CONDICIONAL: la solución es obligatoria solo al resolver o cerrar.
    this.formEstado.controls.nuevoEstado.valueChanges
      .pipe(takeUntilDestroyed())
      .subscribe((estado) => this.ajustarValidacionSolucion(estado));
  }

  protected etiquetaDestino(actual: EstadoTicket, destino: EstadoTicket): string {
    return actual === 'RESUELTO' && destino === 'EN_PROGRESO' ? 'Reabrir (en progreso)' : NOMBRES_ESTADO[destino];
  }

  // ---------- Carga ----------

  private cargar(id: number): void {
    this.vivo.detener();
    this.ticket.set(null);
    this.analisis.set(null);
    this.cargando.set(true);
    this.errorCarga.set('');
    this.exito.set('');
    this.error.set('');

    this.ticketsApi.obtener(id).subscribe({
      next: (ticket) => {
        if (id !== this.id()) return; // llegó tarde: el usuario ya abrió otro ticket
        this.cargando.set(false);
        this.actualizarTicket(ticket);
        this.vivo.seguir(
          ticket.codigoSeguimiento,
          () =>
            forkJoin({
              ticket: this.ticketsApi.obtener(id),
              comentarios: this.ticketsApi.comentarios(id),
              adjuntos: this.adjuntosApi.listarPorTicket(id),
            }),
          (actualizado) => this.alCambiarEnVivo(actualizado),
        );
      },
      error: (err: unknown) => {
        this.cargando.set(false);
        this.errorCarga.set(
          err instanceof HttpErrorResponse && err.status === 404
            ? `El ticket #${id} no existe.`
            : mensajeError(err, 'No se pudo cargar el ticket.'),
        );
      },
    });
    this.cargarIa(id);
  }

  private cargarIa(id: number): void {
    this.cargandoIa.set(true);
    this.ticketsApi.analisisIa(id).subscribe({
      next: (analisis) => {
        this.analisis.set(analisis);
        this.cargandoIa.set(false);
      },
      // 404 = todavía no hay análisis (sigue en proceso o falló). No es un error para mostrar.
      error: () => this.cargandoIa.set(false),
    });
  }

  private alCambiarEnVivo(ticket: Ticket): void {
    this.actualizarTicket(ticket);
    // Si la IA terminó de analizar mientras se miraba el ticket, su sugerencia aparece sola.
    if (!this.analisis() && !this.cargandoIa()) {
      this.ticketsApi.analisisIa(ticket.id).subscribe({ next: (a) => this.analisis.set(a), error: () => {} });
    }
  }

  private actualizarTicket(ticket: Ticket): void {
    this.ticket.set(ticket);
    // Si el estado elegido ya no es válido (el ticket cambió), se propone el primero permitido.
    const control = this.formEstado.controls.nuevoEstado;
    const permitidos = TRANSICIONES[ticket.estado];
    if (!control.value || !permitidos.includes(control.value)) {
      control.setValue(permitidos[0] ?? null);
    }
  }

  private ajustarValidacionSolucion(estado: EstadoTicket | null): void {
    const requiere = estado === 'RESUELTO' || estado === 'CERRADO';
    const solucion = this.formEstado.controls.comentarioSolucion;
    solucion.setValidators(
      requiere
        ? [Validators.required, Validators.maxLength(MAX_SOLUCION), noSoloEspaciosValidator]
        : [Validators.maxLength(MAX_SOLUCION)],
    );
    solucion.updateValueAndValidity();
    this.requiereSolucion.set(requiere);
  }

  // ---------- Acciones ----------

  tomar(): void {
    this.limpiarAvisos();
    this.ticketsApi.tomar(this.id()).subscribe({
      next: (ticket) => {
        this.actualizarTicket(ticket);
        this.exito.set('Tomaste este ticket. La IA ya no responderá automáticamente.');
      },
      error: (err: unknown) => this.error.set(mensajeError(err, 'No se pudo tomar el ticket.')),
    });
  }

  asignar(): void {
    const { tecnicoId } = this.formAsignar.getRawValue();
    if (this.formAsignar.invalid || tecnicoId === null) {
      this.formAsignar.markAllAsTouched();
      return;
    }
    this.limpiarAvisos();
    this.asignando.set(true);
    this.ticketsApi.asignar(this.id(), tecnicoId).subscribe({
      next: (ticket) => {
        this.asignando.set(false);
        this.actualizarTicket(ticket);
        this.formAsignar.reset();
        this.exito.set(`Ticket asignado a ${ticket.tecnicoAsignado}.`);
      },
      error: (err: unknown) => {
        this.asignando.set(false);
        this.error.set(aplicarErroresDelServidor(this.formAsignar, err));
      },
    });
  }

  cambiarEstado(): void {
    if (this.formEstado.invalid) {
      this.formEstado.markAllAsTouched();
      return;
    }
    const { nuevoEstado, comentarioSolucion } = this.formEstado.getRawValue();
    if (!nuevoEstado) return;
    this.limpiarAvisos();
    this.guardandoEstado.set(true);

    this.ticketsApi
      .cambiarEstado(this.id(), {
        nuevoEstado,
        // La solución solo se envía si el estado la pide (el backend la guarda en el chat).
        comentarioSolucion: this.requiereSolucion() ? comentarioSolucion.trim() : undefined,
      })
      .subscribe({
        next: (ticket) => {
          this.guardandoEstado.set(false);
          this.formEstado.controls.comentarioSolucion.reset();
          this.actualizarTicket(ticket);
          this.exito.set(`Estado actualizado a "${NOMBRES_ESTADO[ticket.estado]}".`);
        },
        error: (err: unknown) => {
          this.guardandoEstado.set(false);
          this.error.set(aplicarErroresDelServidor(this.formEstado, err));
        },
      });
  }

  comentar(mensaje: string): void {
    this.enviando.set(true);
    this.ticketsApi.comentar(this.id(), mensaje).subscribe({
      next: (comentario) => {
        this.enviando.set(false);
        this.vivo.agregarComentario(comentario);
        this.entrada()?.limpiar();
      },
      error: (err: unknown) => {
        this.enviando.set(false);
        this.error.set(mensajeError(err, 'No se pudo enviar el comentario.'));
      },
    });
  }

  subirArchivo(archivo: File): void {
    this.subiendo.set(true);
    this.adjuntosApi.subir(this.id(), archivo).subscribe({
      next: (adjunto) => {
        this.subiendo.set(false);
        this.vivo.agregarAdjunto(adjunto);
      },
      error: (err: unknown) => {
        this.subiendo.set(false);
        this.error.set(mensajeError(err, 'No se pudo subir el archivo.'));
      },
    });
  }

  darFeedback(feedback: 'ACEPTADO' | 'CORREGIDO'): void {
    this.ticketsApi.feedbackIa(this.id(), feedback).subscribe({
      next: (analisis) => this.analisis.set(analisis),
      error: (err: unknown) => this.error.set(mensajeError(err, 'No se pudo registrar el feedback.')),
    });
  }

  reanalizar(): void {
    const id = this.id();
    this.cargandoIa.set(true);
    this.ticketsApi.reanalizar(id).subscribe({
      next: (analisis) => {
        this.analisis.set(analisis);
        this.cargandoIa.set(false);
        // La IA pudo cambiar la categoría o la prioridad del ticket.
        this.ticketsApi.obtener(id).subscribe({ next: (t) => this.actualizarTicket(t), error: () => {} });
      },
      error: (err: unknown) => {
        this.cargandoIa.set(false);
        this.error.set(mensajeError(err, 'No se pudo analizar el ticket con la IA.'));
      },
    });
  }

  private limpiarAvisos(): void {
    this.exito.set('');
    this.error.set('');
  }
}

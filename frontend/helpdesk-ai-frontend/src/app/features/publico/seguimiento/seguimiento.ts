import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, input, signal, viewChild } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { forkJoin } from 'rxjs';
import { Ticket } from '../../../core/models/ticket.model';
import { AdjuntoService } from '../../../core/services/adjunto.service';
import { TicketEnVivo } from '../../../core/services/ticket-en-vivo';
import { TicketService } from '../../../core/services/ticket.service';
import { mensajeError } from '../../../core/utils/mensaje-error';
import { codigoSeguimientoValidator } from '../../../core/validators/validadores';
import { Alerta } from '../../../shared/alerta/alerta';
import { CampoError } from '../../../shared/campo-error/campo-error';
import { AdjuntosLista } from '../../../shared/chat/adjuntos-lista';
import { ChatEntrada } from '../../../shared/chat/chat-entrada';
import { ChatHilo } from '../../../shared/chat/chat-hilo';
import { EstadoBadge } from '../../../shared/estado-badge/estado-badge';
import { FechaPipe } from '../../../shared/fecha.pipe';
import { PrioridadChip } from '../../../shared/prioridad-chip/prioridad-chip';
import { Calificacion } from './calificacion';

/**
 * El solicitante consulta su ticket con el código de seguimiento y conversa en vivo
 * (primero con la IA, luego con el técnico). No necesita cuenta.
 */
@Component({
  selector: 'app-seguimiento',
  imports: [
    ReactiveFormsModule,
    CampoError,
    Alerta,
    EstadoBadge,
    PrioridadChip,
    ChatHilo,
    ChatEntrada,
    AdjuntosLista,
    Calificacion,
    FechaPipe,
  ],
  providers: [TicketEnVivo], // una instancia propia: se limpia sola al salir de la página
  templateUrl: './seguimiento.html',
})
export class Seguimiento implements OnInit {
  private readonly tickets = inject(TicketService);
  private readonly adjuntosApi = inject(AdjuntoService);
  private readonly router = inject(Router);
  private readonly ruta = inject(ActivatedRoute);
  protected readonly vivo = inject(TicketEnVivo);

  /** ?codigo=... de la URL (llega como input gracias a withComponentInputBinding). */
  readonly codigoUrl = input<string | undefined>(undefined, { alias: 'codigo' });

  protected readonly form = inject(NonNullableFormBuilder).group({
    codigo: ['', [Validators.required, codigoSeguimientoValidator]],
  });

  protected readonly ticket = signal<Ticket | null>(null);
  protected readonly buscando = signal(false);
  protected readonly enviando = signal(false);
  protected readonly subiendo = signal(false);
  protected readonly error = signal('');

  protected readonly resuelto = computed(() => {
    const estado = this.ticket()?.estado;
    return estado === 'RESUELTO' || estado === 'CERRADO';
  });

  // viewChild: acceso al hijo para limpiar la caja solo cuando el mensaje se guardó.
  private readonly entrada = viewChild(ChatEntrada);

  ngOnInit(): void {
    const codigo = this.codigoUrl();
    if (codigo) {
      this.form.controls.codigo.setValue(codigo.trim());
      this.buscar();
    }
  }

  buscar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const codigo = this.form.controls.codigo.value.trim().toLowerCase();
    this.error.set('');
    this.ticket.set(null);
    this.vivo.detener();
    this.buscando.set(true);

    this.tickets.seguimiento(codigo).subscribe({
      next: (ticket) => {
        this.buscando.set(false);
        this.ticket.set(ticket);
        // La URL guarda el código: al recargar la página se vuelve a mostrar el ticket.
        this.router.navigate([], { relativeTo: this.ruta, queryParams: { codigo }, replaceUrl: true });
        this.vivo.seguir(
          codigo,
          () =>
            forkJoin({
              ticket: this.tickets.seguimiento(codigo),
              comentarios: this.tickets.comentariosPublicos(codigo),
              adjuntos: this.adjuntosApi.listarPorCodigo(codigo),
            }),
          (actualizado) => this.ticket.set(actualizado), // estado o técnico cambiados en vivo
        );
      },
      error: (err: unknown) => {
        this.buscando.set(false);
        this.error.set(
          err instanceof HttpErrorResponse && err.status === 404
            ? 'No encontramos ningún ticket con ese código. Revisa que esté completo.'
            : mensajeError(err, 'No se pudo consultar el ticket.'),
        );
      },
    });
  }

  enviarMensaje(mensaje: string): void {
    const ticket = this.ticket();
    if (!ticket) return;
    this.enviando.set(true);
    this.tickets.comentarPublico(ticket.codigoSeguimiento, mensaje).subscribe({
      next: (comentario) => {
        this.enviando.set(false);
        this.vivo.agregarComentario(comentario);
        this.entrada()?.limpiar();
      },
      error: (err: unknown) => {
        this.enviando.set(false);
        this.error.set(mensajeError(err, 'No se pudo enviar el mensaje.'));
      },
    });
  }

  subirArchivo(archivo: File): void {
    const ticket = this.ticket();
    if (!ticket) return;
    this.subiendo.set(true);
    this.adjuntosApi.subirPorCodigo(ticket.codigoSeguimiento, archivo).subscribe({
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
}

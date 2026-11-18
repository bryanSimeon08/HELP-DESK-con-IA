import { Component, inject, input, output, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Ticket } from '../../../core/models/ticket.model';
import { TicketService } from '../../../core/services/ticket.service';
import { mensajeError } from '../../../core/utils/mensaje-error';
import { CampoError } from '../../../shared/campo-error/campo-error';
import { Estrellas } from '../../../shared/estrellas/estrellas';

/**
 * Encuesta de satisfacción del ticket resuelto.
 *  - input:  el ticket (lo manda la página de seguimiento)
 *  - output: (calificado) con el ticket actualizado, para que la página lo muestre
 *  - model:  [(valor)] con las estrellas — el número elegido vive aquí y en el hijo a la vez
 */
@Component({
  selector: 'app-calificacion',
  imports: [ReactiveFormsModule, Estrellas, CampoError],
  template: `
    <div class="sh-card p-3 text-center bg-light">
      @if (ticket().calificacionSatisfaccion; as nota) {
        <p class="fw-semibold mb-1">
          <i class="bi bi-check-circle-fill text-success me-1"></i>¡Gracias por tu calificación!
        </p>
        <app-estrellas [valor]="nota" [soloLectura]="true" />
        @if (ticket().comentarioSatisfaccion) {
          <p class="small text-muted mt-2 mb-0">“{{ ticket().comentarioSatisfaccion }}”</p>
        }
      } @else {
        <p class="fw-semibold mb-2">¿Cómo calificarías la atención recibida?</p>
        <app-estrellas [(valor)]="estrellas" />

        @if (estrellas() > 0) {
          <form class="mt-2" [formGroup]="form" (ngSubmit)="enviar()">
            <div class="d-flex gap-2 justify-content-center">
              <input class="form-control form-control-sm comentario" formControlName="comentario" maxlength="1000"
                     placeholder="Cuéntanos más (opcional)" aria-label="Comentario de la calificación" />
              <button class="btn btn-primary btn-sm" type="submit" [disabled]="enviando()">
                @if (enviando()) { <span class="spinner-border spinner-border-sm"></span> } @else { Enviar }
              </button>
            </div>
            <app-campo-error [control]="form.controls.comentario" />
          </form>
        }
        @if (error()) {
          <p class="text-danger small mt-2 mb-0" role="alert">{{ error() }}</p>
        }
      }
    </div>
  `,
  styles: `
    .comentario { max-width: 20rem; }
  `,
})
export class Calificacion {
  private readonly tickets = inject(TicketService);

  readonly ticket = input.required<Ticket>();
  readonly calificado = output<Ticket>();

  /** Enlazado en ambos sentidos con <app-estrellas [(valor)]="estrellas" />. */
  protected readonly estrellas = signal(0);
  protected readonly form = new FormGroup({
    comentario: new FormControl('', { nonNullable: true, validators: Validators.maxLength(1000) }),
  });
  protected readonly enviando = signal(false);
  protected readonly error = signal('');

  enviar(): void {
    if (this.estrellas() < 1 || this.form.invalid) return;
    this.enviando.set(true);
    this.error.set('');
    this.tickets
      .calificar(this.ticket().codigoSeguimiento, this.estrellas(), this.form.controls.comentario.value.trim() || undefined)
      .subscribe({
        next: (actualizado) => {
          this.enviando.set(false);
          this.calificado.emit(actualizado);
        },
        error: (err: unknown) => {
          this.enviando.set(false);
          this.error.set(mensajeError(err, 'No se pudo enviar tu calificación.'));
        },
      });
  }
}

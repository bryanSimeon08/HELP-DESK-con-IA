import { Component, input, output } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { noSoloEspaciosValidator } from '../../core/validators/validadores';
import { CampoError } from '../campo-error/campo-error';

/**
 * Caja para escribir un mensaje y adjuntar un archivo.
 * El hijo NO llama a la API: avisa al padre con output() (enviar, archivo) y el padre decide.
 * Cuando el padre confirma que se guardó, llama a limpiar() (lo obtiene con viewChild).
 */
@Component({
  selector: 'app-chat-entrada',
  imports: [ReactiveFormsModule, CampoError],
  template: `
    <form class="d-flex gap-2" [formGroup]="form" (ngSubmit)="alEnviar()">
      <label class="btn btn-outline-secondary mb-0" [class.disabled]="subiendo()" title="Adjuntar imagen o PDF">
        @if (subiendo()) {
          <span class="spinner-border spinner-border-sm"></span>
        } @else {
          <i class="bi bi-paperclip"></i>
        }
        <input type="file" hidden accept="image/*,.pdf" [disabled]="subiendo()" (change)="alElegirArchivo($event)" />
      </label>
      <input class="form-control" formControlName="mensaje" [placeholder]="placeholder()" maxlength="2000"
             [class.is-invalid]="form.controls.mensaje.invalid && form.controls.mensaje.touched" aria-label="Mensaje" />
      <button class="btn btn-primary" type="submit" [disabled]="enviando()" aria-label="Enviar">
        @if (enviando()) {
          <span class="spinner-border spinner-border-sm"></span>
        } @else {
          <i class="bi bi-send"></i>
        }
      </button>
    </form>
    <app-campo-error [control]="form.controls.mensaje" />
  `,
})
export class ChatEntrada {
  readonly placeholder = input('Escribe tu mensaje...');
  readonly enviando = input(false);
  readonly subiendo = input(false);

  readonly enviar = output<string>();
  readonly archivo = output<File>();

  // Con [formGroup] en el <form>, Angular intercepta el envío (ngSubmit) y la página no se recarga.
  protected readonly form = new FormGroup({
    mensaje: new FormControl('', {
      nonNullable: true,
      // Sin "required": en un chat, enviar la caja vacía simplemente no hace nada (y salir de
      // la caja vacía tras enviar no debe mostrar un error).
      validators: [Validators.maxLength(2000), noSoloEspaciosValidator],
    }),
  });

  protected alEnviar(): void {
    if (this.enviando()) return;
    const mensaje = this.form.controls.mensaje;
    if (!mensaje.value) return;
    if (mensaje.invalid) {
      mensaje.markAsTouched();
      return;
    }
    this.enviar.emit(mensaje.value.trim());
  }

  protected alElegirArchivo(evento: Event): void {
    const input = evento.target as HTMLInputElement;
    const elegido = input.files?.[0];
    if (elegido) this.archivo.emit(elegido);
    input.value = ''; // permite volver a elegir el mismo archivo
  }

  /** El padre la llama cuando el mensaje ya se guardó. */
  limpiar(): void {
    this.form.reset();
  }
}

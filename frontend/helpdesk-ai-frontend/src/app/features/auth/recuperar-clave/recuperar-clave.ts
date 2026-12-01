import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';
import { aplicarErroresDelServidor } from '../../../core/utils/errores-formulario';
import { Alerta } from '../../../shared/alerta/alerta';
import { CampoError } from '../../../shared/campo-error/campo-error';
import { Logo } from '../../../shared/logo/logo';

/**
 * "¿Olvidaste tu contraseña?": pide el enlace por correo. La respuesta es la misma exista o no
 * la cuenta (el servidor no revela qué correos están registrados).
 */
@Component({
  selector: 'app-recuperar-clave',
  imports: [ReactiveFormsModule, RouterLink, Alerta, CampoError, Logo],
  template: `
    <div class="row justify-content-center">
      <div class="col-md-6 col-lg-5">
        <div class="text-center mb-4"><app-logo [height]="44" /></div>

        <div class="sh-card p-4 p-md-5">
          <h1 class="h4 fw-bold mb-1">Recuperar contraseña</h1>
          <p class="text-muted small mb-4">
            Escribe el correo de tu cuenta de personal y te enviaremos un enlace para crear una contraseña nueva.
          </p>

          @if (enviado()) {
            <app-alerta tipo="success" [cerrable]="false">{{ enviado() }}</app-alerta>
            <p class="small text-muted mb-0">
              El enlace sirve una sola vez y vence en 30 minutos. Si no te llega, revisa la carpeta de spam
              o pide ayuda a un administrador.
            </p>
          } @else {
            @if (error()) {
              <app-alerta tipo="danger" (cerrar)="error.set('')">{{ error() }}</app-alerta>
            }
            <form [formGroup]="form" (ngSubmit)="enviar()" novalidate>
              <div class="mb-4">
                <label class="form-label" for="email">Correo electrónico</label>
                <input id="email" type="email" class="form-control" formControlName="email" autocomplete="username"
                       placeholder="tucorreo@smarthelp.com"
                       [class.is-invalid]="form.controls.email.invalid && form.controls.email.touched" />
                <app-campo-error [control]="form.controls.email" />
              </div>
              <button type="submit" class="btn btn-primary w-100" [disabled]="enviando()">
                @if (enviando()) {
                  <span class="spinner-border spinner-border-sm me-2"></span>Enviando...
                } @else {
                  <i class="bi bi-envelope me-1"></i>Enviarme el enlace
                }
              </button>
            </form>
          }
        </div>

        <p class="text-center small mt-3"><a routerLink="/login"><i class="bi bi-arrow-left me-1"></i>Volver a iniciar sesión</a></p>
      </div>
    </div>
  `,
})
export class RecuperarClave {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly auth = inject(AuthService);

  protected readonly form = this.fb.group({
    email: ['', [Validators.required, Validators.email, Validators.maxLength(150)]],
  });

  protected readonly enviando = signal(false);
  protected readonly enviado = signal('');
  protected readonly error = signal('');

  enviar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.enviando.set(true);
    this.error.set('');
    this.auth.solicitarRecuperacion(this.form.getRawValue().email.trim()).subscribe({
      next: (respuesta) => {
        this.enviando.set(false);
        this.enviado.set(respuesta.mensaje);
      },
      error: (err: unknown) => {
        this.enviando.set(false);
        this.error.set(aplicarErroresDelServidor(this.form, err));
      },
    });
  }
}

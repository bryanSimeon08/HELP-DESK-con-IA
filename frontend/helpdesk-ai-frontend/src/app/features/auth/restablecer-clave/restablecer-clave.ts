import { Component, inject, input, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';
import { aplicarErroresDelServidor } from '../../../core/utils/errores-formulario';
import { camposIgualesValidator, passwordFuerteValidator } from '../../../core/validators/validadores';
import { Alerta } from '../../../shared/alerta/alerta';
import { CampoError } from '../../../shared/campo-error/campo-error';
import { Logo } from '../../../shared/logo/logo';

/** Contraseña nueva con el enlace del correo (/restablecer-clave?token=...). */
@Component({
  selector: 'app-restablecer-clave',
  imports: [ReactiveFormsModule, RouterLink, Alerta, CampoError, Logo],
  template: `
    <div class="row justify-content-center">
      <div class="col-md-6 col-lg-5">
        <div class="text-center mb-4"><app-logo [height]="44" /></div>

        <div class="sh-card p-4 p-md-5">
          <h1 class="h4 fw-bold mb-1">Crea una contraseña nueva</h1>
          <p class="text-muted small mb-4">Al guardarla se cerrarán las sesiones abiertas de tu cuenta.</p>

          @if (!token()) {
            <app-alerta tipo="warning" [cerrable]="false">
              Falta el código del enlace. Abre el enlace completo que llegó a tu correo o pide uno nuevo.
            </app-alerta>
            <a routerLink="/recuperar-clave" class="btn btn-outline-primary w-100">Pedir un enlace nuevo</a>
          } @else {
            @if (error()) {
              <app-alerta tipo="danger" (cerrar)="error.set('')">
                {{ error() }} <a routerLink="/recuperar-clave" class="alert-link">Pedir un enlace nuevo</a>
              </app-alerta>
            }
            <form [formGroup]="form" (ngSubmit)="guardar()" novalidate>
              <div class="mb-3">
                <label class="form-label" for="claveNueva">Contraseña nueva</label>
                <input id="claveNueva" type="password" class="form-control" formControlName="claveNueva"
                       autocomplete="new-password" placeholder="Mínimo 8 caracteres, con letras y números"
                       [class.is-invalid]="form.controls.claveNueva.invalid && form.controls.claveNueva.touched" />
                <app-campo-error [control]="form.controls.claveNueva" />
              </div>
              <div class="mb-4">
                <label class="form-label" for="confirmarClave">Repite la contraseña</label>
                <input id="confirmarClave" type="password" class="form-control" formControlName="confirmarClave"
                       autocomplete="new-password"
                       [class.is-invalid]="(form.controls.confirmarClave.invalid && form.controls.confirmarClave.touched) || noCoinciden()" />
                <app-campo-error [control]="form.controls.confirmarClave" />
                @if (noCoinciden() && form.controls.confirmarClave.valid) {
                  <div class="invalid-feedback d-block" role="alert">Las contraseñas no coinciden.</div>
                }
              </div>
              <button type="submit" class="btn btn-primary w-100" [disabled]="guardando()">
                @if (guardando()) {
                  <span class="spinner-border spinner-border-sm me-2"></span>Guardando...
                } @else {
                  <i class="bi bi-check2 me-1"></i>Guardar contraseña
                }
              </button>
            </form>
          }
        </div>
      </div>
    </div>
  `,
})
export class RestablecerClave {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  /** ?token= del enlace del correo. */
  readonly token = input<string>();

  protected readonly form = this.fb.group(
    {
      claveNueva: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72), passwordFuerteValidator]],
      confirmarClave: ['', [Validators.required]],
    },
    { validators: camposIgualesValidator('claveNueva', 'confirmarClave') },
  );

  protected readonly guardando = signal(false);
  protected readonly error = signal('');

  protected noCoinciden(): boolean {
    return this.form.hasError('camposDistintos') && this.form.controls.confirmarClave.touched;
  }

  guardar(): void {
    const token = this.token();
    if (this.form.invalid || !token) {
      this.form.markAllAsTouched();
      return;
    }
    const { claveNueva, confirmarClave } = this.form.getRawValue();
    this.guardando.set(true);
    this.error.set('');
    this.auth.restablecerClave(token, claveNueva, confirmarClave).subscribe({
      next: () => {
        // El servidor cerró todas las sesiones de la cuenta: si este navegador tenía una, ya no sirve.
        if (this.auth.estaAutenticado()) {
          this.auth.logout();
        }
        this.router.navigate(['/login'], { queryParams: { motivo: 'clave' } });
      },
      error: (err: unknown) => {
        this.guardando.set(false);
        // El enlace vencido o ya usado llega como error del campo "token" (no está en el formulario).
        this.error.set(aplicarErroresDelServidor(this.form, err, { clavesCoinciden: 'confirmarClave' }));
      },
    });
  }
}

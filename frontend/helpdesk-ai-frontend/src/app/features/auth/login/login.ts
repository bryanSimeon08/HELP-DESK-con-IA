import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, input, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';
import { mensajeError } from '../../../core/utils/mensaje-error';
import { Alerta } from '../../../shared/alerta/alerta';
import { CampoError } from '../../../shared/campo-error/campo-error';
import { Logo } from '../../../shared/logo/logo';

/** Ingreso del personal. Los parámetros ?volver= y ?motivo= llegan como inputs. */
@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, RouterLink, Alerta, CampoError, Logo],
  templateUrl: './login.html',
})
export class Login {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  /** A dónde quería ir antes de que el guard lo mandara aquí (?volver=/tickets/5). */
  readonly volver = input<string>();
  /** ?motivo=sesion cuando la sesión venció y no se pudo renovar. */
  readonly motivo = input<string>();

  protected readonly form = this.fb.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required]],
  });

  protected readonly ingresando = signal(false);
  protected readonly error = signal('');
  protected readonly verPassword = signal(false);

  ingresar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.ingresando.set(true);
    this.error.set('');
    const { email, password } = this.form.getRawValue();

    this.auth.login({ email: email.trim(), password }).subscribe({
      next: () => this.router.navigateByUrl(this.destino()),
      error: (err: unknown) => {
        this.ingresando.set(false);
        this.error.set(
          err instanceof HttpErrorResponse && err.status === 401
            ? 'Correo o contraseña incorrectos.'
            : mensajeError(err, 'No se pudo iniciar sesión.'),
        );
      },
    });
  }

  /** Solo rutas internas ("/algo"): evita que ?volver=https://sitio-malicioso redirija fuera. */
  private destino(): string {
    const volver = this.volver();
    return volver && volver.startsWith('/') && !volver.startsWith('//') && !volver.startsWith('/login')
      ? volver
      : '/tickets';
  }
}

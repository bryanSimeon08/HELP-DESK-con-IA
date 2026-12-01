import { httpResource } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Usuario } from '../../../core/models/usuario.model';
import { UsuarioService } from '../../../core/services/administracion.service';
import { AuthService } from '../../../core/services/auth.service';
import { aplicarErroresDelServidor } from '../../../core/utils/errores-formulario';
import { mensajeError } from '../../../core/utils/mensaje-error';
import { camposIgualesValidator, passwordFuerteValidator } from '../../../core/validators/validadores';
import { Alerta } from '../../../shared/alerta/alerta';
import { CampoError } from '../../../shared/campo-error/campo-error';
import { Panel } from '../../../shared/panel/panel';

/** Perfil del usuario con sesión (GET /api/perfil con el JWT) y cambio de su contraseña. */
@Component({
  selector: 'app-mi-cuenta',
  imports: [ReactiveFormsModule, RouterLink, Alerta, CampoError, Panel],
  templateUrl: './mi-cuenta.html',
  styles: `
    .avatar-grande { width: 3.5rem; height: 3.5rem; font-size: 1.4rem; }
  `,
})
export class MiCuenta {
  private readonly usuariosApi = inject(UsuarioService);
  private readonly auth = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);

  protected readonly perfil = httpResource<Usuario>(() => this.usuariosApi.urlPerfil);
  protected readonly error = computed(() =>
    this.perfil.error() ? mensajeError(this.perfil.error(), 'No se pudo cargar tu perfil.') : '',
  );
  protected readonly expira = computed(() => {
    const expira = this.auth.sesion()?.expira;
    return expira ? new Date(expira).toLocaleTimeString('es-PE', { hour: '2-digit', minute: '2-digit' }) : '—';
  });

  // Mismas reglas que CambiarClaveRequest (ClaveSegura en el backend).
  protected readonly formClave = this.fb.group(
    {
      claveActual: ['', [Validators.required]],
      claveNueva: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72), passwordFuerteValidator]],
      confirmarClave: ['', [Validators.required]],
    },
    { validators: camposIgualesValidator('claveNueva', 'confirmarClave') },
  );

  protected readonly guardandoClave = signal(false);
  protected readonly exitoClave = signal('');
  protected readonly errorClave = signal('');

  protected noCoinciden(): boolean {
    return this.formClave.hasError('camposDistintos') && this.formClave.controls.confirmarClave.touched;
  }

  cambiarClave(): void {
    if (this.formClave.invalid) {
      this.formClave.markAllAsTouched();
      return;
    }
    this.guardandoClave.set(true);
    this.exitoClave.set('');
    this.errorClave.set('');

    this.usuariosApi.cambiarMiClave(this.formClave.getRawValue()).subscribe({
      next: () => {
        this.guardandoClave.set(false);
        this.formClave.reset();
        this.exitoClave.set('Contraseña actualizada. Cerramos tu sesión en los demás dispositivos; aquí sigues conectado.');
      },
      error: (err: unknown) => {
        this.guardandoClave.set(false);
        // claveActual incorrecta → bajo ese campo; reglas de grupo del backend → bajo el campo que corresponde.
        this.errorClave.set(
          aplicarErroresDelServidor(this.formClave, err, { clavesCoinciden: 'confirmarClave', claveDistinta: 'claveNueva' }),
        );
      },
    });
  }
}

import { httpResource } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { Rol, Usuario } from '../../../core/models/usuario.model';
import { UsuarioService } from '../../../core/services/administracion.service';
import { AuthService } from '../../../core/services/auth.service';
import { aplicarErroresDelServidor } from '../../../core/utils/errores-formulario';
import { mensajeError } from '../../../core/utils/mensaje-error';
import {
  camposIgualesValidator,
  noSoloEspaciosValidator,
  passwordFuerteValidator,
} from '../../../core/validators/validadores';
import { Alerta } from '../../../shared/alerta/alerta';
import { CampoError } from '../../../shared/campo-error/campo-error';
import { KpiCard } from '../../../shared/kpi-card/kpi-card';
import { Panel } from '../../../shared/panel/panel';

/** Cuentas de técnicos y administradores (solo ADMIN). */
@Component({
  selector: 'app-equipo',
  imports: [ReactiveFormsModule, Alerta, CampoError, KpiCard, Panel],
  templateUrl: './equipo.html',
})
export class Equipo {
  private readonly usuariosApi = inject(UsuarioService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  /** El administrador con sesión: no puede desactivarse ni cambiar su clave desde aquí. */
  protected readonly miEmail = this.auth.email;

  protected readonly usuarios = httpResource<Usuario[]>(() => this.usuariosApi.url);
  protected readonly lista = computed(() => (this.usuarios.hasValue() ? this.usuarios.value() : []));
  protected readonly errorLista = computed(() =>
    this.usuarios.error() ? mensajeError(this.usuarios.error(), 'No se pudo cargar el equipo.') : '',
  );

  protected readonly kpis = computed(() => {
    const usuarios = this.lista();
    return {
      tecnicos: usuarios.filter((u) => u.rol === 'TECNICO').length,
      activos: usuarios.filter((u) => u.activo).length,
      inactivos: usuarios.filter((u) => !u.activo).length,
      carga: usuarios.reduce((suma, u) => suma + u.ticketsActivos, 0),
    };
  });

  // Mismas reglas que CrearUsuarioRequest. La confirmación se valida en el GRUPO (validador cruzado).
  protected readonly form = this.fb.group(
    {
      nombre: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(120), noSoloEspaciosValidator]],
      email: ['', [Validators.required, Validators.email, Validators.maxLength(150)]],
      password: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72), passwordFuerteValidator]],
      confirmarPassword: ['', [Validators.required]],
      rol: this.fb.control<Rol>('TECNICO'),
    },
    { validators: camposIgualesValidator('password', 'confirmarPassword') },
  );

  protected readonly mostrarFormulario = signal(false);
  protected readonly creando = signal(false);
  protected readonly exito = signal('');
  protected readonly error = signal('');

  // ---------- Editar una cuenta existente: datos o contraseña ----------

  protected readonly editando = signal<Usuario | null>(null);
  protected readonly modoEdicion = signal<'datos' | 'clave'>('datos');
  protected readonly guardando = signal(false);

  protected readonly formEditar = this.fb.group({
    nombre: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(120), noSoloEspaciosValidator]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(150)]],
    rol: this.fb.control<Rol>('TECNICO'),
  });

  protected readonly formClave = this.fb.group(
    {
      claveNueva: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72), passwordFuerteValidator]],
      confirmarClave: ['', [Validators.required]],
    },
    { validators: camposIgualesValidator('claveNueva', 'confirmarClave') },
  );

  alternarFormulario(): void {
    this.mostrarFormulario.update((v) => !v);
    this.editando.set(null);
    this.form.reset();
    this.error.set('');
  }

  abrirEdicion(usuario: Usuario, modo: 'datos' | 'clave'): void {
    this.mostrarFormulario.set(false);
    this.exito.set('');
    this.error.set('');
    this.editando.set(usuario);
    this.modoEdicion.set(modo);
    this.formEditar.reset({ nombre: usuario.nombre, email: usuario.email, rol: usuario.rol });
    this.formClave.reset();
  }

  cerrarEdicion(): void {
    this.editando.set(null);
  }

  protected claveNoCoincide(): boolean {
    return this.formClave.hasError('camposDistintos') && this.formClave.controls.confirmarClave.touched;
  }

  guardarEdicion(): void {
    const usuario = this.editando();
    if (!usuario) return;
    if (this.formEditar.invalid) {
      this.formEditar.markAllAsTouched();
      return;
    }
    const datos = this.formEditar.getRawValue();
    const nuevoEmail = datos.email.trim();
    this.guardando.set(true);
    this.error.set('');

    this.usuariosApi.editar(usuario.id, { ...datos, nombre: datos.nombre.trim(), email: nuevoEmail }).subscribe({
      next: (actualizado) => {
        this.guardando.set(false);
        // Si cambió MI correo, el servidor cerró mis sesiones: hay que volver a entrar.
        if (usuario.email === this.miEmail() && nuevoEmail !== usuario.email) {
          this.auth.logout();
          this.router.navigate(['/login'], { queryParams: { motivo: 'datos' } });
          return;
        }
        const avisoSesion =
          nuevoEmail !== usuario.email || datos.rol !== usuario.rol
            ? ' Sus sesiones abiertas se cerraron: deberá volver a iniciar sesión.'
            : '';
        this.exito.set(`Datos de ${actualizado.nombre} actualizados.${avisoSesion}`);
        this.editando.set(null);
        this.usuarios.reload();
      },
      error: (err: unknown) => {
        this.guardando.set(false);
        // 409 correo de otra cuenta → bajo "email"; 422 (quitarse el rol de admin) → arriba.
        this.error.set(aplicarErroresDelServidor(this.formEditar, err));
      },
    });
  }

  guardarClave(): void {
    const usuario = this.editando();
    if (!usuario) return;
    if (this.formClave.invalid) {
      this.formClave.markAllAsTouched();
      return;
    }
    this.guardando.set(true);
    this.error.set('');

    this.usuariosApi.fijarClave(usuario.id, this.formClave.getRawValue()).subscribe({
      next: () => {
        this.guardando.set(false);
        this.exito.set(
          `Contraseña de ${usuario.nombre} actualizada. Su cuenta quedó desbloqueada y sus sesiones abiertas se cerraron.`,
        );
        this.editando.set(null);
        this.usuarios.reload();
      },
      error: (err: unknown) => {
        this.guardando.set(false);
        this.error.set(aplicarErroresDelServidor(this.formClave, err, { clavesCoinciden: 'confirmarClave' }));
      },
    });
  }

  /** El error del grupo se muestra bajo la confirmación, cuando el usuario ya la escribió. */
  protected noCoinciden(): boolean {
    return this.form.hasError('camposDistintos') && this.form.controls.confirmarPassword.touched;
  }

  crear(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const datos = this.form.getRawValue();
    this.creando.set(true);
    this.error.set('');

    this.usuariosApi.crear({ ...datos, nombre: datos.nombre.trim(), email: datos.email.trim() }).subscribe({
      next: (creado) => {
        this.creando.set(false);
        this.exito.set(`Usuario ${creado.nombre} creado correctamente.`);
        this.mostrarFormulario.set(false);
        this.form.reset();
        this.usuarios.reload();
      },
      error: (err: unknown) => {
        this.creando.set(false);
        // 409 email duplicado → bajo "email"; passwordsCoinciden (@AssertTrue) → bajo la confirmación.
        this.error.set(aplicarErroresDelServidor(this.form, err, { passwordsCoinciden: 'confirmarPassword' }));
      },
    });
  }

  cambiarEstado(usuario: Usuario, activo: boolean): void {
    this.exito.set('');
    this.error.set('');
    this.usuariosApi.cambiarEstado(usuario.id, activo).subscribe({
      next: (actualizado) => {
        this.exito.set(activo ? `${actualizado.nombre} fue reactivado.` : `${actualizado.nombre} fue desactivado.`);
        this.usuarios.reload();
      },
      error: (err: unknown) => this.error.set(mensajeError(err, 'No se pudo actualizar el estado del usuario.')),
    });
  }
}

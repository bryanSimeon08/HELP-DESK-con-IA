import { httpResource } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Rol, Usuario } from '../../../core/models/usuario.model';
import { UsuarioService } from '../../../core/services/administracion.service';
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

  alternarFormulario(): void {
    this.mostrarFormulario.update((v) => !v);
    this.form.reset();
    this.error.set('');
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

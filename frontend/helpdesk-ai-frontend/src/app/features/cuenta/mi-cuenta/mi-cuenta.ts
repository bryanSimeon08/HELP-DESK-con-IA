import { httpResource } from '@angular/common/http';
import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Usuario } from '../../../core/models/usuario.model';
import { UsuarioService } from '../../../core/services/administracion.service';
import { AuthService } from '../../../core/services/auth.service';
import { mensajeError } from '../../../core/utils/mensaje-error';
import { Panel } from '../../../shared/panel/panel';

/** Perfil del usuario con sesión (GET /api/perfil con el JWT). */
@Component({
  selector: 'app-mi-cuenta',
  imports: [RouterLink, Panel],
  template: `
    <div class="row justify-content-center">
      <div class="col-md-8 col-lg-6">
        <h1 class="h4 fw-bold mb-3">Mi cuenta</h1>

        @if (error()) {
          <div class="sh-card p-4 text-center text-danger" role="alert">
            <p class="mb-2">{{ error() }}</p>
            <button class="btn btn-outline-danger btn-sm" type="button" (click)="perfil.reload()">Reintentar</button>
          </div>
        } @else if (perfil.isLoading()) {
          <p class="text-muted" role="status"><span class="spinner-border spinner-border-sm me-2"></span>Cargando tu perfil...</p>
        } @else if (perfil.hasValue()) {
          @let u = perfil.value();
          <app-panel>
            <div class="d-flex align-items-center gap-3 mb-4">
              <span class="sh-avatar avatar-grande">{{ u.nombre.charAt(0).toUpperCase() }}</span>
              <div>
                <h2 class="h5 fw-bold mb-0">{{ u.nombre }}</h2>
                <span class="text-muted small">{{ u.email }}</span>
              </div>
            </div>

            <dl class="row mb-0 small">
              <dt class="col-5 text-muted fw-normal">Rol</dt>
              <dd class="col-7 fw-semibold">{{ u.rol === 'ADMIN' ? 'Administrador' : 'Técnico' }}</dd>
              <dt class="col-5 text-muted fw-normal">Estado</dt>
              <dd class="col-7">
                <span class="badge" [class.bg-success]="u.activo" [class.bg-secondary]="!u.activo">{{ u.activo ? 'Activa' : 'Inactiva' }}</span>
              </dd>
              <dt class="col-5 text-muted fw-normal">Tickets en curso</dt>
              <dd class="col-7 fw-semibold">{{ u.ticketsActivos }}</dd>
              <dt class="col-5 text-muted fw-normal">Acceso actual vence</dt>
              <dd class="col-7 mb-0">{{ expira() }} <span class="text-muted">(se renueva solo)</span></dd>
            </dl>
          </app-panel>
          <a routerLink="/tickets" class="btn btn-outline-primary btn-sm mt-3"><i class="bi bi-kanban me-1"></i>Ir a la bandeja</a>
        }
      </div>
    </div>
  `,
  styles: `
    .avatar-grande { width: 3.5rem; height: 3.5rem; font-size: 1.4rem; }
  `,
})
export class MiCuenta {
  private readonly urlPerfil = inject(UsuarioService).urlPerfil;
  private readonly auth = inject(AuthService);

  protected readonly perfil = httpResource<Usuario>(() => this.urlPerfil);
  protected readonly error = computed(() =>
    this.perfil.error() ? mensajeError(this.perfil.error(), 'No se pudo cargar tu perfil.') : '',
  );
  protected readonly expira = computed(() => {
    const expira = this.auth.sesion()?.expira;
    return expira ? new Date(expira).toLocaleTimeString('es-PE', { hour: '2-digit', minute: '2-digit' }) : '—';
  });
}

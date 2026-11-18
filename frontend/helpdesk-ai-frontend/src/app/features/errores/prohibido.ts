import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';

/** 403: hay sesión, pero el rol no alcanza (p. ej. un técnico entrando a /equipo). */
@Component({
  selector: 'app-prohibido',
  imports: [RouterLink],
  template: `
    <div class="text-center py-5">
      <div class="display-4 fw-bold text-warning mb-2"><i class="bi bi-shield-lock"></i> 403</div>
      <h1 class="h4 fw-bold">No tienes permiso para ver esta página</h1>
      <p class="text-muted mb-4">Esta sección es solo para administradores. Si crees que es un error, pide acceso a tu administrador.</p>
      @if (auth.estaAutenticado()) {
        <a routerLink="/tickets" class="btn btn-primary"><i class="bi bi-kanban me-1"></i>Volver a la bandeja</a>
      } @else {
        <a routerLink="/login" class="btn btn-primary">Iniciar sesión</a>
      }
    </div>
  `,
})
export class Prohibido {
  protected readonly auth = inject(AuthService);
}

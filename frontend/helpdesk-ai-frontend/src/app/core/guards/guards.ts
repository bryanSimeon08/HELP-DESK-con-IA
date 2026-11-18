import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';

// Los guards protegen la NAVEGACIÓN (qué pantallas se ven). La seguridad real de los datos
// está en Spring Security: aunque alguien se salte un guard, la API responde 401/403.

/** ¿Hay sesión? Si no, al login recordando a dónde quería ir (?volver=...). */
export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  return auth.estaAutenticado()
    ? true
    : inject(Router).createUrlTree(['/login'], { queryParams: { volver: state.url } });
};

/** ¿Tiene alguno de los roles que pide la ruta en data.roles? Si no, a /prohibido. */
export const rolGuard: CanActivateFn = (route) => {
  const roles = (route.data['roles'] as string[] | undefined) ?? [];
  return inject(AuthService).tieneRol(...roles) ? true : inject(Router).createUrlTree(['/prohibido']);
};

/** Pantallas del solicitante (crear ticket, seguimiento): el personal ya tiene su bandeja. */
export const invitadoGuard: CanActivateFn = () => {
  return inject(AuthService).estaAutenticado() ? inject(Router).createUrlTree(['/tickets']) : true;
};

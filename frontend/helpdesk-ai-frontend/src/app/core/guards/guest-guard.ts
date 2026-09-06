import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';
import { Auth } from '../services/auth';

// Rutas del solicitante (crear ticket, seguimiento público): el staff logueado
// ya tiene su propia bandeja, no debería usar el flujo de invitado.
export const guestGuard: CanActivateFn = () => {
  const auth = inject(Auth);
  const router = inject(Router);

  if (!auth.estaAutenticado()) {
    return true;
  }

  router.navigate(['/tickets']);
  return false;
};

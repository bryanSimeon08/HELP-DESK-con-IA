import { HttpContextToken, HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, finalize, switchMap, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AuthService } from '../services/auth.service';
import { CargaService } from '../services/carga.service';

// Los interceptores reciben CADA petición de HttpClient antes de que salga.
// Se registran en app.config.ts y se ejecutan en ese orden: carga → auth → error.

/** Barra de carga global: cuenta la petición al salir y la descuenta al terminar (éxito o error). */
export const cargaInterceptor: HttpInterceptorFn = (req, next) => {
  const carga = inject(CargaService);
  carga.iniciar();
  return next(req).pipe(finalize(() => carga.terminar()));
};

/**
 * Agrega "Authorization: Bearer <token>" a las peticiones hacia NUESTRA API (nunca a otros
 * dominios, para no filtrar la credencial). Las peticiones son inmutables: se clona.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const token = inject(AuthService).token();
  const esNuestraApi = req.url.startsWith(environment.apiUrl);
  if (!token || !esNuestraApi) {
    return next(req);
  }
  return next(req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }));
};

/** Marca la petición repetida tras renovar el token (para no reintentar en bucle). */
const REINTENTO = new HttpContextToken<boolean>(() => false);

/**
 * Reacción centralizada a 401 y 403:
 *  - 401 con sesión: el access token (15 min) venció → se renueva con el refresh token y se
 *    repite la petición una vez. Si la renovación falla, se cierra la sesión y se va al login.
 *  - 403: sesión válida pero sin el rol necesario → página /prohibido.
 * Las URL de /auth se excluyen: un 401 al iniciar sesión solo significa clave incorrecta.
 */
export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  return next(req).pipe(
    catchError((err: HttpErrorResponse) => {
      const esAuth = req.url.includes('/auth/');

      if (err.status === 401 && !esAuth && auth.estaAutenticado() && !req.context.get(REINTENTO)) {
        return auth.refrescar().pipe(
          switchMap((token) =>
            next(req.clone({
              setHeaders: { Authorization: `Bearer ${token}` },
              context: req.context.set(REINTENTO, true),
            })),
          ),
          catchError((errRefresco: unknown) => {
            // Solo si falló la renovación (no la petición repetida) se cierra la sesión.
            if (errRefresco instanceof HttpErrorResponse && errRefresco.url?.includes('/auth/refresh')) {
              auth.logout();
              router.navigate(['/login'], { queryParams: { volver: router.url, motivo: 'sesion' } });
            }
            return throwError(() => errRefresco);
          }),
        );
      }

      if (err.status === 403) {
        router.navigate(['/prohibido']);
      }
      return throwError(() => err); // el componente también puede reaccionar
    }),
  );
};

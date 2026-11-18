import { HttpErrorResponse } from '@angular/common/http';
import { ErrorApi } from '../models/auth.model';

/**
 * Traduce un error HTTP a un mensaje claro para el usuario. Si el backend mandó su propio
 * "mensaje" (GlobalExceptionHandler) se usa ese; si no, uno según el código.
 * El status 0 significa que no hubo respuesta: API apagada, URL mal escrita o CORS bloqueado.
 */
export function mensajeError(err: unknown, porDefecto = 'Ocurrió un error inesperado.'): string {
  if (!(err instanceof HttpErrorResponse)) {
    return porDefecto;
  }
  const cuerpo = err.error as Partial<ErrorApi> | null;
  if (err.status !== 0 && cuerpo?.mensaje && err.status !== 400) {
    return cuerpo.mensaje;
  }
  switch (err.status) {
    case 0:
      return 'No hay conexión con el servidor. ¿Está encendida la API?';
    case 400:
      return primerErrorDeCampo(err) ?? cuerpo?.mensaje ?? 'Los datos enviados no son válidos.';
    case 401:
      return 'Tu sesión no es válida. Inicia sesión nuevamente.';
    case 403:
      return 'No tienes permisos para realizar esta acción.';
    case 404:
      return 'El recurso solicitado no existe.';
    case 429:
      return 'Hiciste demasiadas solicitudes seguidas. Espera unos minutos e intenta de nuevo.';
    default:
      return err.status >= 500 ? 'Error interno del servidor. Intenta más tarde.' : `Error inesperado (${err.status}).`;
  }
}

/** Errores por campo que mandó el backend ({ dni: "...", email: "..." }), si los hay. */
export function erroresDeCampo(err: unknown): Record<string, string> {
  if (err instanceof HttpErrorResponse) {
    return (err.error as Partial<ErrorApi> | null)?.errores ?? {};
  }
  return {};
}

function primerErrorDeCampo(err: HttpErrorResponse): string | undefined {
  return Object.values(erroresDeCampo(err))[0];
}

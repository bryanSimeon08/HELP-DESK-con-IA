import { HttpErrorResponse } from '@angular/common/http';
import { erroresDeCampo, mensajeError } from './mensaje-error';

/** Semana 16: cada código HTTP se traduce a un mensaje claro en vez de una pantalla en blanco. */
describe('mensajeError', () => {
  const error = (status: number, cuerpo: unknown = null) =>
    new HttpErrorResponse({ status, error: cuerpo, url: 'http://localhost:8080/api/tickets' });

  it('status 0: sin respuesta (API apagada, URL errada o CORS bloqueado)', () => {
    expect(mensajeError(error(0))).toContain('No hay conexión con el servidor');
  });

  it('usa el "mensaje" que manda el GlobalExceptionHandler', () => {
    expect(mensajeError(error(404, { status: 404, mensaje: 'Ticket no encontrado' }))).toBe('Ticket no encontrado');
  });

  it('400: muestra el primer error de campo', () => {
    const cuerpo = { status: 400, mensaje: 'Hay campos con datos inválidos', errores: { celular: 'Celular inválido' } };
    expect(mensajeError(error(400, cuerpo))).toBe('Celular inválido');
    expect(erroresDeCampo(error(400, cuerpo))).toEqual({ celular: 'Celular inválido' });
  });

  it('sin cuerpo JSON: mensaje según el código', () => {
    expect(mensajeError(error(401))).toContain('sesión');
    expect(mensajeError(error(403))).toContain('permisos');
    expect(mensajeError(error(404))).toContain('no existe');
    expect(mensajeError(error(500))).toContain('servidor');
  });

  it('un error que no es HTTP usa el mensaje por defecto', () => {
    expect(mensajeError(new Error('x'), 'Algo salió mal')).toBe('Algo salió mal');
  });
});

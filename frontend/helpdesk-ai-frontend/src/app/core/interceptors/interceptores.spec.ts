import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AuthService } from '../services/auth.service';
import { authInterceptor, errorInterceptor } from './interceptores';

/**
 * Semana 16: los dos interceptores de los que depende la integración con Spring Boot.
 * authInterceptor → sin él, la petición va sin Authorization y la API responde 401.
 * errorInterceptor → 401 renueva el token o manda al login; 403 lleva a /prohibido.
 */
describe('interceptores', () => {
  const api = environment.apiUrl;
  let token: string | null;
  let autenticado: boolean;
  let auth: { token: () => string | null; estaAutenticado: () => boolean; refrescar: ReturnType<typeof vi.fn>; logout: ReturnType<typeof vi.fn> };
  let http: HttpClient;
  let backend: HttpTestingController;
  let router: Router;

  beforeEach(() => {
    token = 'token-viejo';
    autenticado = true;
    auth = {
      token: () => token,
      estaAutenticado: () => autenticado,
      refrescar: vi.fn(),
      logout: vi.fn(),
    };
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([authInterceptor, errorInterceptor])),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: auth },
      ],
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
    vi.spyOn(router, 'navigate').mockResolvedValue(true);
  });

  afterEach(() => backend.verify());

  it('agrega "Bearer <token>" a las peticiones hacia nuestra API', () => {
    http.get(`${api}/tickets`).subscribe();
    const req = backend.expectOne(`${api}/tickets`);
    expect(req.request.headers.get('Authorization')).toBe('Bearer token-viejo');
    req.flush([]);
  });

  it('no envía el token a otros dominios', () => {
    http.get('https://otro-sitio.com/datos').subscribe();
    const req = backend.expectOne('https://otro-sitio.com/datos');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush({});
  });

  it('sin sesión la petición sale sin Authorization', () => {
    token = null;
    http.get(`${api}/categorias`).subscribe();
    const req = backend.expectOne(`${api}/categorias`);
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush([]);
  });

  it('un objeto viaja como JSON (no hace falta JSON.stringify)', () => {
    http.post(`${api}/tickets`, { titulo: 'Impresora' }).subscribe();
    const req = backend.expectOne(`${api}/tickets`);
    expect(req.request.detectContentTypeHeader()).toBe('application/json');
    expect(req.request.body).toEqual({ titulo: 'Impresora' });
    req.flush({});
  });

  it('401 con sesión: renueva el token y repite la petición una sola vez', () => {
    auth.refrescar.mockReturnValue(of('token-nuevo'));
    let respuesta: unknown;
    http.get(`${api}/tickets`).subscribe((r) => (respuesta = r));

    backend.expectOne(`${api}/tickets`).flush({ status: 401 }, { status: 401, statusText: 'Unauthorized' });
    const repetida = backend.expectOne(`${api}/tickets`);
    expect(repetida.request.headers.get('Authorization')).toBe('Bearer token-nuevo');
    repetida.flush([{ id: 1 }]);

    expect(auth.refrescar).toHaveBeenCalledTimes(1);
    expect(respuesta).toEqual([{ id: 1 }]);
  });

  it('si la renovación falla, cierra la sesión y va al login', () => {
    auth.refrescar.mockReturnValue(
      http.post(`${api}/auth/refresh`, { refreshToken: 'vencido' }),
    );
    let error: unknown;
    http.get(`${api}/tickets`).subscribe({ error: (e) => (error = e) });

    backend.expectOne(`${api}/tickets`).flush({}, { status: 401, statusText: 'Unauthorized' });
    backend.expectOne(`${api}/auth/refresh`).flush({}, { status: 401, statusText: 'Unauthorized' });

    expect(auth.logout).toHaveBeenCalled();
    expect(router.navigate).toHaveBeenCalledWith(['/login'], expect.objectContaining({ queryParams: expect.objectContaining({ motivo: 'sesion' }) }));
    expect(error).toBeTruthy();
  });

  it('un 401 en el login (clave incorrecta) no intenta renovar nada', () => {
    let status = 0;
    http.post(`${api}/auth/login`, {}).subscribe({ error: (e) => (status = e.status) });
    backend.expectOne(`${api}/auth/login`).flush({}, { status: 401, statusText: 'Unauthorized' });
    expect(auth.refrescar).not.toHaveBeenCalled();
    expect(status).toBe(401);
  });

  it('403: lleva a /prohibido y el componente también recibe el error', () => {
    let status = 0;
    http.get(`${api}/dashboard/resumen`).subscribe({ error: (e) => (status = e.status) });
    backend.expectOne(`${api}/dashboard/resumen`).flush({}, { status: 403, statusText: 'Forbidden' });
    expect(router.navigate).toHaveBeenCalledWith(['/prohibido']);
    expect(status).toBe(403);
  });

  it('status 0 (API apagada o CORS) llega al componente sin redirigir', () => {
    auth.refrescar.mockReturnValue(throwError(() => new Error('no debería llamarse')));
    let status = -1;
    http.get(`${api}/tickets`).subscribe({ error: (e) => (status = e.status) });
    backend.expectOne(`${api}/tickets`).error(new ProgressEvent('error'), { status: 0 });
    expect(status).toBe(0);
    expect(router.navigate).not.toHaveBeenCalled();
    expect(auth.refrescar).not.toHaveBeenCalled();
  });
});

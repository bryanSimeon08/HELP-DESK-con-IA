import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../environments/environment';
import { LoginResponse } from '../models/auth.model';
import { AuthService } from './auth.service';

describe('AuthService', () => {
  const api = `${environment.apiUrl}/auth`;
  let auth: AuthService;
  let backend: HttpTestingController;

  const respuestaLogin: LoginResponse = {
    token: 'access-1',
    tipo: 'Bearer',
    expiraEnSegundos: 900,
    refreshToken: 'refresh-1',
    email: 'tecnico@smarthelp.com',
    rol: 'TECNICO',
  };

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    auth = TestBed.inject(AuthService);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  function iniciarSesion(): void {
    auth.login({ email: 'tecnico@smarthelp.com', password: 'Clave12345' }).subscribe();
    backend.expectOne(`${api}/login`).flush(respuestaLogin);
  }

  it('login guarda la sesión con el rol', () => {
    iniciarSesion();
    expect(auth.estaAutenticado()).toBe(true);
    expect(auth.rol()).toBe('TECNICO');
    expect(auth.token()).toBe('access-1');
  });

  it('salir borra la sesión local y avisa al servidor para revocarla', () => {
    iniciarSesion();
    auth.logout();

    expect(auth.estaAutenticado()).toBe(false);
    expect(sessionStorage.length).toBe(0);
    const req = backend.expectOne(`${api}/logout`);
    expect(req.request.body).toEqual({ refreshToken: 'refresh-1' });
    req.flush(null, { status: 204, statusText: 'No Content' });
  });

  it('salir sin conexión igual cierra la sesión local', () => {
    iniciarSesion();
    auth.logout();
    backend.expectOne(`${api}/logout`).error(new ProgressEvent('error'), { status: 0 });
    expect(auth.estaAutenticado()).toBe(false);
  });

  it('salir sin sesión no llama al servidor', () => {
    auth.logout();
    backend.expectNone(`${api}/logout`);
  });

  it('restablecer la clave envía el token del enlace y la contraseña nueva', () => {
    auth.restablecerClave('abc123', 'Nueva12345', 'Nueva12345').subscribe();
    const req = backend.expectOne(`${api}/restablecer-clave`);
    expect(req.request.body).toEqual({ token: 'abc123', claveNueva: 'Nueva12345', confirmarClave: 'Nueva12345' });
    req.flush(null, { status: 204, statusText: 'No Content' });
  });
});

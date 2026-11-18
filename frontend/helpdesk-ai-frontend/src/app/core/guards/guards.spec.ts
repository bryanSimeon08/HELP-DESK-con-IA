import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { authGuard, rolGuard } from './guards';

describe('guards', () => {
  const autenticado = signal(false);
  const rol = signal<string | null>(null);

  beforeEach(() => {
    autenticado.set(false);
    rol.set(null);
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: {
            estaAutenticado: autenticado,
            tieneRol: (...roles: string[]) => rol() !== null && roles.includes(rol()!),
          },
        },
      ],
    });
  });

  const ejecutar = (guard: typeof authGuard, data: Record<string, unknown> = {}, url = '/equipo') =>
    TestBed.runInInjectionContext(() =>
      guard({ data } as unknown as ActivatedRouteSnapshot, { url } as RouterStateSnapshot),
    );

  const url = (resultado: unknown) => TestBed.inject(Router).serializeUrl(resultado as UrlTree);

  it('authGuard manda al login recordando la página pedida', () => {
    expect(url(ejecutar(authGuard))).toBe('/login?volver=%2Fequipo');
  });

  it('authGuard deja pasar con sesión', () => {
    autenticado.set(true);
    expect(ejecutar(authGuard)).toBe(true);
  });

  it('rolGuard manda a /prohibido si el rol no alcanza', () => {
    rol.set('TECNICO');
    expect(url(ejecutar(rolGuard, { roles: ['ADMIN'] }))).toBe('/prohibido');
  });

  it('rolGuard deja pasar al rol correcto', () => {
    rol.set('ADMIN');
    expect(ejecutar(rolGuard, { roles: ['ADMIN'] })).toBe(true);
  });
});

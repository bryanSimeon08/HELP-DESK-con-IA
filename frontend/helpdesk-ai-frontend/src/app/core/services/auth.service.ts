import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, finalize, map, shareReplay, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import { LoginRequest, LoginResponse, Sesion } from '../models/auth.model';

const CLAVE_SESION = 'smarthelp_sesion';

/**
 * Sesión del personal (técnicos y administradores) con JWT.
 *
 *  - El estado vive en un signal: la barra de navegación y los guards se actualizan solos.
 *  - Se guarda en sessionStorage: sobrevive a una recarga, pero se borra al cerrar la pestaña
 *    (más prudente que localStorage ante un XSS, como recomienda el laboratorio 14).
 *  - El access token dura 15 minutos; cuando vence, errorInterceptor pide uno nuevo con el
 *    refresh token (refrescar()) y repite la petición sin que el usuario lo note.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/auth`;

  private readonly _sesion = signal<Sesion | null>(this.leerSesionGuardada());
  readonly sesion = this._sesion.asReadonly();
  readonly estaAutenticado = computed(() => this._sesion() !== null);
  readonly rol = computed(() => this._sesion()?.rol ?? null);
  readonly email = computed(() => this._sesion()?.email ?? null);
  readonly esAdmin = computed(() => this.rol() === 'ADMIN');

  // Si varias peticiones reciben 401 a la vez, todas esperan el MISMO refresh.
  private refrescoEnCurso: Observable<string> | null = null;

  login(datos: LoginRequest): Observable<LoginResponse> {
    return this.http
      .post<LoginResponse>(`${this.url}/login`, datos)
      .pipe(tap((respuesta) => this.guardarSesion(respuesta)));
  }

  /** Pide un access token nuevo con el refresh token. Devuelve el token nuevo. */
  refrescar(): Observable<string> {
    const sesion = this._sesion();
    if (!sesion) {
      throw new Error('No hay sesión para renovar');
    }
    this.refrescoEnCurso ??= this.http
      .post<LoginResponse>(`${this.url}/refresh`, { refreshToken: sesion.refreshToken })
      .pipe(
        tap((respuesta) => this.guardarSesion(respuesta)),
        map((respuesta) => respuesta.token),
        finalize(() => (this.refrescoEnCurso = null)),
        shareReplay(1),
      );
    return this.refrescoEnCurso;
  }

  logout(): void {
    sessionStorage.removeItem(CLAVE_SESION);
    this._sesion.set(null);
  }

  /** Token para la cabecera Authorization (lo usa authInterceptor). */
  token(): string | null {
    return this._sesion()?.token ?? null;
  }

  tieneRol(...roles: string[]): boolean {
    const rol = this.rol();
    return rol !== null && roles.includes(rol);
  }

  private guardarSesion(respuesta: LoginResponse): void {
    const sesion: Sesion = {
      token: respuesta.token,
      refreshToken: respuesta.refreshToken,
      email: respuesta.email,
      rol: respuesta.rol,
      expira: Date.now() + respuesta.expiraEnSegundos * 1000,
    };
    sessionStorage.setItem(CLAVE_SESION, JSON.stringify(sesion));
    this._sesion.set(sesion);
  }

  private leerSesionGuardada(): Sesion | null {
    try {
      const guardada = sessionStorage.getItem(CLAVE_SESION);
      return guardada ? (JSON.parse(guardada) as Sesion) : null;
    } catch {
      return null;
    }
  }
}

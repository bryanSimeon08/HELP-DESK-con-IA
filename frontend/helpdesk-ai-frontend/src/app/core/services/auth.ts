import { Service, signal, computed, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface LoginRequest {
  email: string;
  password: string;
}

export interface LoginResponse {
  token: string;
  email: string;
  rol: 'ADMIN' | 'TECNICO';
}

const TOKEN_KEY = 'helpdeskai_token';
const ROL_KEY = 'helpdeskai_rol';
const EMAIL_KEY = 'helpdeskai_email';

@Service()
export class Auth {
  private readonly tokenSignal = signal<string | null>(localStorage.getItem(TOKEN_KEY));
  private readonly rolSignal = signal<string | null>(localStorage.getItem(ROL_KEY));
  private readonly emailSignal = signal<string | null>(localStorage.getItem(EMAIL_KEY));

  readonly estaAutenticado = computed(() => this.tokenSignal() !== null);
  readonly rol = computed(() => this.rolSignal());
  readonly email = computed(() => this.emailSignal());

  private http = inject(HttpClient);

  login(credenciales: LoginRequest): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${environment.apiUrl}/auth/login`, credenciales).pipe(
      tap((respuesta) => {
        localStorage.setItem(TOKEN_KEY, respuesta.token);
        localStorage.setItem(ROL_KEY, respuesta.rol);
        localStorage.setItem(EMAIL_KEY, respuesta.email);
        this.tokenSignal.set(respuesta.token);
        this.rolSignal.set(respuesta.rol);
        this.emailSignal.set(respuesta.email);
      })
    );
  }

  logout(): void {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(ROL_KEY);
    localStorage.removeItem(EMAIL_KEY);
    this.tokenSignal.set(null);
    this.rolSignal.set(null);
    this.emailSignal.set(null);
  }

  obtenerToken(): string | null {
    return this.tokenSignal();
  }
}

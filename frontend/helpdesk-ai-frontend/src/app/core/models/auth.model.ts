import { Rol } from './usuario.model';

export interface LoginRequest {
  email: string;
  password: string;
}

/** Respuesta de POST /api/auth/login y /api/auth/refresh. */
export interface LoginResponse {
  token: string;
  tipo: 'Bearer';
  expiraEnSegundos: number;
  refreshToken: string;
  email: string;
  rol: Rol;
}

/** Lo que la app guarda de la sesión (en sessionStorage). */
export interface Sesion {
  token: string;
  refreshToken: string;
  email: string;
  rol: Rol;
  expira: number; // milisegundos (Date.now()) en que vence el access token
}

/** Formato de error del GlobalExceptionHandler de Spring Boot. */
export interface ErrorApi {
  timestamp: string;
  status: number;
  error: string;
  mensaje: string;
  ruta: string;
  errores?: Record<string, string>;
}

import axios, { type InternalAxiosRequestConfig } from 'axios';

// En desarrollo apunta al backend local; en producción se configura con VITE_API_URL.
export const API_URL: string = import.meta.env.VITE_API_URL ?? 'http://localhost:8080/api';

export const TOKEN_KEY = 'helpdeskai_token';
export const REFRESH_KEY = 'helpdeskai_refresh';
export const ROL_KEY = 'helpdeskai_rol';
export const EMAIL_KEY = 'helpdeskai_email';

export const http = axios.create({ baseURL: API_URL });

export function limpiarSesion() {
  [TOKEN_KEY, REFRESH_KEY, ROL_KEY, EMAIL_KEY].forEach((k) => localStorage.removeItem(k));
}

// Cada petición sale con "Authorization: Bearer <access token>" si hay sesión iniciada.
http.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY);
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// El access token dura 15 minutos. Cuando el backend responde 401 a una petición que SÍ
// llevaba token, se pide uno nuevo con el refresh token y se reintenta la petición una vez.
// Si el refresh también falla (venció a los 7 días o fue revocado), se cierra la sesión.
let renovando: Promise<string> | null = null;

function renovarAccessToken(): Promise<string> {
  const refreshToken = localStorage.getItem(REFRESH_KEY);
  if (!refreshToken) return Promise.reject(new Error('Sin refresh token'));

  renovando ??= axios
    .post<{ token: string }>(`${API_URL}/auth/refresh`, { refreshToken })
    .then((r) => {
      localStorage.setItem(TOKEN_KEY, r.data.token);
      return r.data.token;
    })
    .finally(() => {
      renovando = null;
    });
  return renovando;
}

http.interceptors.response.use(
  (response) => response,
  async (error) => {
    const original = error.config as (InternalAxiosRequestConfig & { _reintento?: boolean }) | undefined;
    const enviabaToken = Boolean(original?.headers?.Authorization);

    if (axios.isAxiosError(error) && error.response?.status === 401 && enviabaToken && original && !original._reintento) {
      original._reintento = true;
      try {
        const nuevo = await renovarAccessToken();
        original.headers.Authorization = `Bearer ${nuevo}`;
        return http(original);
      } catch {
        limpiarSesion();
        window.location.assign('/login?expirada=1');
      }
    }
    return Promise.reject(error);
  }
);

/**
 * Mensaje de error que devuelve el backend, si existe: `mensaje` (GlobalExceptionHandler,
 * 401/403, 429) o el primer error de validación de `errores` (400).
 */
export function mensajeDeError(err: unknown, porDefecto: string): string {
  if (axios.isAxiosError(err)) {
    const data = err.response?.data as { mensaje?: string; errores?: Record<string, string> } | undefined;
    if (data?.mensaje) return data.mensaje;
    const primerError = data?.errores && Object.values(data.errores)[0];
    if (primerError) return primerError;
  }
  return porDefecto;
}

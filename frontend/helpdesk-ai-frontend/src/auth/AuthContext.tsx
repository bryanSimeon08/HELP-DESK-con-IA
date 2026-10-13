import { createContext, useCallback, useContext, useMemo, useState, type ReactNode } from 'react';
import { EMAIL_KEY, REFRESH_KEY, ROL_KEY, TOKEN_KEY, limpiarSesion } from '../api/http';
import { authApi } from '../api/services';
import type { LoginRequest, LoginResponse } from '../api/types';

interface AuthState {
  token: string | null;
  rol: string | null;
  email: string | null;
  estaAutenticado: boolean;
  esAdmin: boolean;
  login: (credenciales: LoginRequest) => Promise<LoginResponse>;
  logout: () => void;
}

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setToken] = useState(() => localStorage.getItem(TOKEN_KEY));
  const [rol, setRol] = useState(() => localStorage.getItem(ROL_KEY));
  const [email, setEmail] = useState(() => localStorage.getItem(EMAIL_KEY));

  const login = useCallback(async (credenciales: LoginRequest) => {
    const respuesta = await authApi.login(credenciales);
    localStorage.setItem(TOKEN_KEY, respuesta.token);
    localStorage.setItem(REFRESH_KEY, respuesta.refreshToken);
    localStorage.setItem(ROL_KEY, respuesta.rol);
    localStorage.setItem(EMAIL_KEY, respuesta.email);
    setToken(respuesta.token);
    setRol(respuesta.rol);
    setEmail(respuesta.email);
    return respuesta;
  }, []);

  const logout = useCallback(() => {
    limpiarSesion();
    setToken(null);
    setRol(null);
    setEmail(null);
  }, []);

  const value = useMemo<AuthState>(
    () => ({
      token,
      rol,
      email,
      estaAutenticado: token !== null,
      esAdmin: token !== null && rol === 'ADMIN',
      login,
      logout,
    }),
    [token, rol, email, login, logout]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth debe usarse dentro de <AuthProvider>');
  return ctx;
}

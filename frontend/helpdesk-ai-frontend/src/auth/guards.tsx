import { Navigate, Outlet } from 'react-router-dom';
import { useAuth } from './AuthContext';

/** Rutas del staff: requieren haber iniciado sesión. */
export function RequireAuth() {
  const { estaAutenticado } = useAuth();
  return estaAutenticado ? <Outlet /> : <Navigate to="/login" replace />;
}

/** Rutas solo para administradores (dashboard, equipo). */
export function RequireAdmin() {
  const { esAdmin } = useAuth();
  return esAdmin ? <Outlet /> : <Navigate to="/tickets" replace />;
}

/**
 * Rutas del solicitante (crear ticket, seguimiento público): el staff logueado
 * ya tiene su propia bandeja, no debería usar el flujo de invitado.
 */
export function GuestOnly() {
  const { estaAutenticado } = useAuth();
  return estaAutenticado ? <Navigate to="/tickets" replace /> : <Outlet />;
}

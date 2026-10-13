import { lazy, Suspense, useEffect } from 'react';
import { Navigate, Route, Routes } from 'react-router-dom';
import AOS from 'aos';
import { GuestOnly, RequireAdmin, RequireAuth } from './auth/guards';
import { Navbar } from './components/Navbar';

// Carga diferida por página (code splitting).
const Landing = lazy(() => import('./pages/Landing'));
const Login = lazy(() => import('./pages/Login'));
const CrearTicket = lazy(() => import('./pages/CrearTicket'));
const Seguimiento = lazy(() => import('./pages/Seguimiento'));
const Bandeja = lazy(() => import('./pages/Bandeja'));
const DetalleTicket = lazy(() => import('./pages/DetalleTicket'));
const Dashboard = lazy(() => import('./pages/Dashboard'));
const Equipo = lazy(() => import('./pages/Equipo'));
const Categorias = lazy(() => import('./pages/Categorias'));

export default function App() {
  useEffect(() => {
    AOS.init({ duration: 600, once: true, offset: 60, easing: 'ease-out-cubic' });
  }, []);

  return (
    <div className="sh-app">
      <Navbar />
      <main className="container py-4 sh-main">
        <Suspense fallback={<p className="text-muted">Cargando...</p>}>
          <Routes>
            <Route path="/" element={<Landing />} />
            <Route path="/login" element={<Login />} />

            <Route element={<GuestOnly />}>
              <Route path="/crear-ticket" element={<CrearTicket />} />
              <Route path="/seguimiento" element={<Seguimiento />} />
            </Route>

            <Route element={<RequireAuth />}>
              <Route path="/tickets" element={<Bandeja />} />
              <Route path="/tickets/:id" element={<DetalleTicket />} />
            </Route>

            <Route element={<RequireAdmin />}>
              <Route path="/dashboard" element={<Dashboard />} />
              <Route path="/equipo" element={<Equipo />} />
              <Route path="/categorias" element={<Categorias />} />
            </Route>

            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </Suspense>
      </main>
      <footer className="border-top py-3 mt-auto">
        <div className="container d-flex flex-column flex-sm-row justify-content-between align-items-center gap-2 small text-muted">
          <span>© {new Date().getFullYear()} SmartHelp — Sistema inteligente de gestión de incidencias</span>
          <span className="d-flex align-items-center gap-1">
            <i className="bi bi-cpu"></i> Clasificación asistida por IA
          </span>
        </div>
      </footer>
    </div>
  );
}

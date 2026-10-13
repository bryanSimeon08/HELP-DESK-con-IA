import { useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { Logo } from './Logo';

const claseLink = ({ isActive }: { isActive: boolean }) =>
  `nav-link sh-nav-link px-3${isActive ? ' active' : ''}`;

export function Navbar() {
  const auth = useAuth();
  const navigate = useNavigate();
  const [abierto, setAbierto] = useState(false);

  const cerrar = () => setAbierto(false);

  const cerrarSesion = () => {
    auth.logout();
    cerrar();
    navigate('/login');
  };

  return (
    <nav className="navbar navbar-expand-lg bg-white sticky-top sh-navbar">
      <div className="container">
        <Link className="navbar-brand d-flex align-items-center py-1" to="/" onClick={cerrar}>
          <Logo height={34} />
        </Link>

        <button
          className="navbar-toggler border-0"
          type="button"
          aria-controls="shNavContent"
          aria-expanded={abierto}
          aria-label="Abrir menú"
          onClick={() => setAbierto((v) => !v)}
        >
          <span className="navbar-toggler-icon"></span>
        </button>

        <div className={`collapse navbar-collapse${abierto ? ' show' : ''}`} id="shNavContent">
          <div className="d-flex flex-column flex-lg-row gap-lg-1 align-items-lg-center ms-auto">
            {auth.estaAutenticado ? (
              <>
                <NavLink className={claseLink} to="/tickets" onClick={cerrar}>
                  <i className="bi bi-kanban me-1"></i>Bandeja
                </NavLink>

                {auth.esAdmin && (
                  <>
                    <NavLink className={claseLink} to="/dashboard" onClick={cerrar}>
                      <i className="bi bi-bar-chart me-1"></i>Dashboard
                    </NavLink>
                    <NavLink className={claseLink} to="/equipo" onClick={cerrar}>
                      <i className="bi bi-people me-1"></i>Equipo
                    </NavLink>
                    <NavLink className={claseLink} to="/categorias" onClick={cerrar}>
                      <i className="bi bi-tags me-1"></i>Categorías
                    </NavLink>
                  </>
                )}

                <div className="vr d-none d-lg-block mx-2" style={{ height: '1.5rem' }}></div>

                <div className="d-flex align-items-center gap-2 px-2 py-1">
                  <span className="sh-avatar">{auth.email?.charAt(0).toUpperCase()}</span>
                  <div className="d-none d-md-flex flex-column lh-sm">
                    <span className="small fw-semibold text-body">{auth.email}</span>
                    <span className="sh-role-badge">{auth.rol}</span>
                  </div>
                </div>

                <button className="btn btn-sm btn-outline-secondary ms-lg-1" onClick={cerrarSesion}>
                  <i className="bi bi-box-arrow-right me-1"></i>Salir
                </button>
              </>
            ) : (
              <>
                <NavLink className={claseLink} to="/crear-ticket" onClick={cerrar}>
                  <i className="bi bi-plus-circle me-1"></i>Crear ticket
                </NavLink>
                <NavLink className={claseLink} to="/seguimiento" onClick={cerrar}>
                  <i className="bi bi-search me-1"></i>Mi ticket
                </NavLink>
                <Link className="btn btn-sm btn-primary ms-lg-2" to="/login" onClick={cerrar}>
                  <i className="bi bi-shield-lock me-1"></i>Ingresar (staff)
                </Link>
              </>
            )}
          </div>
        </div>
      </div>
    </nav>
  );
}

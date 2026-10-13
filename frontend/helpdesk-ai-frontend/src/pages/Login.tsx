import { useState, type FormEvent } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { Logo } from '../components/Logo';
import { Alerta } from '../components/TicketBadges';

export default function Login() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [cargando, setCargando] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const ingresar = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setCargando(true);
    try {
      await login({ email, password });
      navigate('/tickets');
    } catch {
      setError('Correo o contraseña incorrectos.');
    } finally {
      setCargando(false);
    }
  };

  return (
    <div className="row justify-content-center">
      <div className="col-md-5">
        <div className="text-center mb-4">
          <Logo height={44} />
        </div>

        <div className="sh-card p-4 p-md-5">
          <h4 className="fw-bold mb-1">Acceso de personal</h4>
          <p className="text-muted small mb-4">Ingreso exclusivo para técnicos y administradores.</p>

          {error && <Alerta tipo="danger">{error}</Alerta>}
          {!error && searchParams.get('expirada') && (
            <Alerta tipo="danger">Tu sesión expiró. Vuelve a iniciar sesión.</Alerta>
          )}

          <form onSubmit={ingresar}>
            <div className="mb-3">
              <label className="form-label" htmlFor="email">Correo electrónico</label>
              <div className="input-group">
                <span className="input-group-text bg-white"><i className="bi bi-envelope"></i></span>
                <input
                  id="email"
                  type="email"
                  className="form-control"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  required
                  placeholder="tucorreo@smarthelp.com"
                />
              </div>
            </div>
            <div className="mb-4">
              <label className="form-label" htmlFor="password">Contraseña</label>
              <div className="input-group">
                <span className="input-group-text bg-white"><i className="bi bi-lock"></i></span>
                <input
                  id="password"
                  type="password"
                  className="form-control"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  required
                  placeholder="••••••••"
                />
              </div>
            </div>
            <button type="submit" className="btn btn-primary btn-lg w-100" disabled={cargando}>
              {cargando ? (
                <><span className="spinner-border spinner-border-sm me-2"></span>Ingresando...</>
              ) : (
                <><i className="bi bi-box-arrow-in-right me-1"></i>Ingresar</>
              )}
            </button>
          </form>
        </div>

        <p className="text-center text-muted small mt-3">
          <i className="bi bi-shield-lock me-1"></i>¿Necesitas reportar una incidencia?{' '}
          <Link to="/crear-ticket" className="fw-semibold">Crea un ticket aquí</Link>
        </p>
      </div>
    </div>
  );
}

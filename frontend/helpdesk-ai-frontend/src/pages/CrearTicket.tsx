import { useEffect, useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { mensajeDeError } from '../api/http';
import { categoriaApi, ticketApi } from '../api/services';
import type { Categoria } from '../api/types';
import { Alerta } from '../components/TicketBadges';

const FORM_VACIO = {
  nombreSolicitante: '',
  emailSolicitante: '',
  telefonoSolicitante: '',
  titulo: '',
  descripcion: '',
  categoriaId: '',
};

export default function CrearTicket() {
  const [categorias, setCategorias] = useState<Categoria[]>([]);
  const [form, setForm] = useState(FORM_VACIO);
  const [cargando, setCargando] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [codigoGenerado, setCodigoGenerado] = useState<string | null>(null);

  useEffect(() => {
    categoriaApi.listar().then(setCategorias).catch(() => setCategorias([]));
  }, []);

  const campo = (nombre: keyof typeof FORM_VACIO) => ({
    value: form[nombre],
    onChange: (e: { target: { value: string } }) => setForm((f) => ({ ...f, [nombre]: e.target.value })),
  });

  const enviar = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setCargando(true);
    try {
      const ticket = await ticketApi.crear({
        nombreSolicitante: form.nombreSolicitante,
        emailSolicitante: form.emailSolicitante,
        telefonoSolicitante: form.telefonoSolicitante || undefined,
        titulo: form.titulo,
        descripcion: form.descripcion,
        categoriaId: form.categoriaId ? Number(form.categoriaId) : null,
      });
      setCodigoGenerado(ticket.codigoSeguimiento);
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo registrar el ticket. Verifica los datos e intenta de nuevo.'));
    } finally {
      setCargando(false);
    }
  };

  const nuevoTicket = () => {
    setCodigoGenerado(null);
    setForm(FORM_VACIO);
  };

  return (
    <>
      <section className="sh-hero sh-gradient rounded-4 text-white p-4 p-md-5 mb-4">
        <div className="row align-items-center g-4">
          <div className="col-lg-7">
            <span className="badge bg-white text-primary-dark bg-opacity-75 mb-3 fw-semibold px-3 py-2">
              <i className="bi bi-stars me-1"></i>Clasificación automática con IA
            </span>
            <h1 className="fw-bold mb-3">Reporta una incidencia en segundos</h1>
            <p className="fs-5 opacity-90 mb-0">
              Sin crear cuenta, sin formularios eternos. Nuestra IA analiza tu ticket y le asigna categoría y
              prioridad automáticamente para que el equipo técnico responda más rápido.
            </p>
          </div>
          <div className="col-lg-5 d-none d-lg-block">
            <div className="d-flex flex-column gap-3">
              <div className="d-flex align-items-center gap-3 bg-white bg-opacity-10 rounded-3 p-3">
                <i className="bi bi-lightning-charge-fill fs-3"></i>
                <div>
                  <div className="fw-semibold">Respuesta priorizada</div>
                  <div className="small opacity-75">La IA detecta urgencias reales</div>
                </div>
              </div>
              <div className="d-flex align-items-center gap-3 bg-white bg-opacity-10 rounded-3 p-3">
                <i className="bi bi-clipboard-check fs-3"></i>
                <div>
                  <div className="fw-semibold">Seguimiento simple</div>
                  <div className="small opacity-75">Un código, sin necesidad de login</div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      {codigoGenerado ? (
        <div className="row justify-content-center">
          <div className="col-md-7">
            <div className="sh-card p-4 p-md-5 text-center">
              <div
                className="sh-icon-badge bg-success bg-opacity-10 text-success mx-auto mb-3"
                style={{ width: '4rem', height: '4rem', fontSize: '1.75rem' }}
              >
                <i className="bi bi-check-lg"></i>
              </div>
              <h4 className="fw-bold mb-2">¡Ticket registrado!</h4>
              <p className="text-muted">Guarda este código para hacer seguimiento a tu solicitud:</p>
              <div className="sh-code-box fw-bold fs-5 my-3">{codigoGenerado}</div>
              <p className="text-muted small mb-4">
                <i className="bi bi-envelope me-1"></i>También te lo enviamos a tu correo. La IA ya está analizando
                tu ticket para asignarle categoría y prioridad.
              </p>
              <div className="d-flex gap-2 justify-content-center">
                <Link className="btn btn-primary" to={`/seguimiento?codigo=${codigoGenerado}`}>
                  <i className="bi bi-search me-1"></i>Ver seguimiento
                </Link>
                <button className="btn btn-outline-secondary" onClick={nuevoTicket}>
                  Crear otro ticket
                </button>
              </div>
            </div>
          </div>
        </div>
      ) : (
        <div className="row justify-content-center">
          <div className="col-lg-8">
            <div className="sh-card p-4 p-md-5">
              <div className="d-flex align-items-center gap-3 mb-4">
                <div className="sh-icon-badge">
                  <i className="bi bi-pencil-square"></i>
                </div>
                <div>
                  <h4 className="fw-bold mb-0">Cuéntanos qué pasó</h4>
                  <p className="text-muted small mb-0">No necesitas crear una cuenta.</p>
                </div>
              </div>

              {error && <Alerta tipo="danger">{error}</Alerta>}

              <form onSubmit={enviar}>
                <div className="row">
                  <div className="col-md-6 mb-3">
                    <label className="form-label">Nombre completo</label>
                    <div className="input-group">
                      <span className="input-group-text bg-white"><i className="bi bi-person"></i></span>
                      <input className="form-control" required maxLength={120} placeholder="Ej. Ana Torres" {...campo('nombreSolicitante')} />
                    </div>
                  </div>
                  <div className="col-md-6 mb-3">
                    <label className="form-label">Correo electrónico</label>
                    <div className="input-group">
                      <span className="input-group-text bg-white"><i className="bi bi-envelope"></i></span>
                      <input
                        type="email"
                        className="form-control"
                        required
                        maxLength={150}
                        placeholder="tucorreo@empresa.com"
                        {...campo('emailSolicitante')}
                      />
                    </div>
                  </div>
                </div>

                <div className="row">
                  <div className="col-md-6 mb-3">
                    <label className="form-label">Teléfono (opcional)</label>
                    <div className="input-group">
                      <span className="input-group-text bg-white"><i className="bi bi-telephone"></i></span>
                      <input className="form-control" maxLength={20} {...campo('telefonoSolicitante')} />
                    </div>
                  </div>
                  <div className="col-md-6 mb-3">
                    <label className="form-label">Categoría</label>
                    <div className="input-group">
                      <span className="input-group-text bg-white"><i className="bi bi-tags"></i></span>
                      <select className="form-select" {...campo('categoriaId')}>
                        <option value="">Selecciona (opcional)</option>
                        {categorias.map((c) => (
                          <option key={c.id} value={c.id}>{c.nombre}</option>
                        ))}
                      </select>
                    </div>
                  </div>
                </div>

                <div className="mb-3">
                  <label className="form-label">Título del problema</label>
                  <input
                    className="form-control"
                    required
                    maxLength={150}
                    placeholder="Ej. No puedo acceder al sistema interno"
                    {...campo('titulo')}
                  />
                </div>

                <div className="mb-3">
                  <label className="form-label">Describe el problema</label>
                  <textarea
                    className="form-control"
                    rows={4}
                    required
                    maxLength={5000}
                    placeholder="Cuéntanos qué sucede, desde cuándo, y a quién afecta..."
                    {...campo('descripcion')}
                  ></textarea>
                </div>

                <div className="d-flex align-items-start gap-2 sh-ia-note p-3 mb-4">
                  <i className="bi bi-stars fs-5 text-primary"></i>
                  <span className="small text-muted">
                    La prioridad de tu ticket la determina automáticamente nuestra IA según la descripción — no
                    necesitas indicarla tú.
                  </span>
                </div>

                <button type="submit" className="btn btn-primary btn-lg w-100" disabled={cargando}>
                  {cargando ? (
                    <><span className="spinner-border spinner-border-sm me-2"></span>Enviando...</>
                  ) : (
                    <><i className="bi bi-send me-1"></i>Enviar ticket</>
                  )}
                </button>
              </form>
            </div>
          </div>
        </div>
      )}
    </>
  );
}

import { useEffect, useMemo, useState, type FormEvent } from 'react';
import { mensajeDeError } from '../api/http';
import { usuarioApi } from '../api/services';
import type { Rol, Usuario } from '../api/types';
import { Alerta, KpiCard } from '../components/TicketBadges';

const FORM_VACIO = { nombre: '', email: '', password: '', rol: 'TECNICO' as Rol };

export default function Equipo() {
  const [usuarios, setUsuarios] = useState<Usuario[]>([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [mensajeExito, setMensajeExito] = useState<string | null>(null);
  const [mostrarFormulario, setMostrarFormulario] = useState(false);
  const [creando, setCreando] = useState(false);
  const [form, setForm] = useState(FORM_VACIO);

  useEffect(() => {
    usuarioApi
      .listarTodos()
      .then(setUsuarios)
      .catch(() => setError('No se pudo cargar el equipo.'))
      .finally(() => setCargando(false));
  }, []);

  const kpis = useMemo(
    () => ({
      tecnicos: usuarios.filter((u) => u.rol === 'TECNICO').length,
      activos: usuarios.filter((u) => u.activo).length,
      inactivos: usuarios.filter((u) => !u.activo).length,
      carga: usuarios.reduce((suma, u) => suma + u.ticketsActivos, 0),
    }),
    [usuarios]
  );

  const toggleFormulario = () => {
    setMostrarFormulario((v) => !v);
    setError(null);
  };

  const crear = async (e: FormEvent) => {
    e.preventDefault();
    if (!form.nombre.trim() || !form.email.trim() || form.password.length < 8) return;

    setCreando(true);
    setError(null);
    try {
      const creado = await usuarioApi.crear(form);
      setUsuarios((lista) => [...lista, creado]);
      setMensajeExito(`Usuario ${creado.nombre} creado correctamente.`);
      setMostrarFormulario(false);
      setForm(FORM_VACIO);
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo crear el usuario.'));
    } finally {
      setCreando(false);
    }
  };

  const cambiarEstado = (usuario: Usuario, activo: boolean) =>
    usuarioApi
      .cambiarEstado(usuario.id, activo)
      .then((actualizado) => {
        setUsuarios((lista) => lista.map((u) => (u.id === actualizado.id ? actualizado : u)));
        setMensajeExito(activo ? `${actualizado.nombre} fue reactivado.` : `${actualizado.nombre} fue desactivado.`);
      })
      .catch(() => setError('No se pudo actualizar el estado del usuario.'));

  const campo = (nombre: keyof typeof FORM_VACIO) => ({
    value: form[nombre],
    onChange: (e: { target: { value: string } }) => setForm((f) => ({ ...f, [nombre]: e.target.value })),
  });

  return (
    <>
      <div className="d-flex justify-content-between align-items-start flex-wrap gap-2 mb-4">
        <div>
          <h4 className="fw-bold mb-0">Equipo</h4>
          <p className="text-muted small mb-0">Administra las cuentas de técnicos y administradores.</p>
        </div>
        <button className="btn btn-primary btn-sm" onClick={toggleFormulario}>
          <i className="bi bi-person-plus me-1"></i>Nuevo usuario
        </button>
      </div>

      {mensajeExito && <Alerta tipo="success">{mensajeExito}</Alerta>}
      {error && <Alerta tipo="danger">{error}</Alerta>}

      {mostrarFormulario && (
        <div className="sh-card p-4 mb-4">
          <h6 className="fw-bold mb-3"><i className="bi bi-person-plus me-1"></i>Crear nuevo usuario</h6>
          <form onSubmit={crear}>
            <div className="row g-3">
              <div className="col-md-6">
                <label className="form-label small">Nombre completo</label>
                <input className="form-control" required placeholder="Ej. Ana Torres" {...campo('nombre')} />
              </div>
              <div className="col-md-6">
                <label className="form-label small">Correo electrónico</label>
                <input type="email" className="form-control" required placeholder="tucorreo@smarthelp.com" {...campo('email')} />
              </div>
              <div className="col-md-6">
                <label className="form-label small">Contraseña temporal</label>
                <input
                  type="password"
                  className="form-control"
                  required
                  minLength={8}
                  placeholder="Mínimo 8 caracteres"
                  {...campo('password')}
                />
              </div>
              <div className="col-md-6">
                <label className="form-label small">Rol</label>
                <select className="form-select" {...campo('rol')}>
                  <option value="TECNICO">Técnico</option>
                  <option value="ADMIN">Administrador</option>
                </select>
              </div>
            </div>

            <div className="d-flex gap-2 mt-3">
              <button type="submit" className="btn btn-primary" disabled={creando}>
                {creando ? (
                  <><span className="spinner-border spinner-border-sm me-2"></span>Creando...</>
                ) : (
                  <><i className="bi bi-check2 me-1"></i>Crear usuario</>
                )}
              </button>
              <button type="button" className="btn btn-outline-secondary" onClick={toggleFormulario}>
                Cancelar
              </button>
            </div>
          </form>
        </div>
      )}

      {cargando ? (
        <p className="text-muted">Cargando equipo...</p>
      ) : (
        <>
          <div className="row row-cols-2 row-cols-md-4 g-3 mb-4">
            <div className="col"><KpiCard icono="bi-people" color="primary" valor={kpis.tecnicos} etiqueta="Técnicos" /></div>
            <div className="col"><KpiCard icono="bi-person-check" color="success" valor={kpis.activos} etiqueta="Activos" /></div>
            <div className="col"><KpiCard icono="bi-person-dash" color="secondary" valor={kpis.inactivos} etiqueta="Inactivos" /></div>
            <div className="col"><KpiCard icono="bi-kanban" color="warning" valor={kpis.carga} etiqueta="Tickets en curso asignados" /></div>
          </div>

          <div className="sh-card p-0">
            <div className="table-responsive">
              <table className="table table-hover align-middle mb-0 sh-tabla-equipo">
                <thead>
                  <tr>
                    <th>Nombre</th>
                    <th>Correo</th>
                    <th>Rol</th>
                    <th>Estado</th>
                    <th>Tickets en curso</th>
                    <th className="text-end">Acciones</th>
                  </tr>
                </thead>
                <tbody>
                  {usuarios.map((u) => (
                    <tr key={u.id}>
                      <td className="fw-semibold">{u.nombre}</td>
                      <td className="text-muted small">{u.email}</td>
                      <td><span className="sh-chip">{u.rol === 'ADMIN' ? 'Administrador' : 'Técnico'}</span></td>
                      <td>
                        {u.activo ? (
                          <span className="badge bg-success-subtle text-success">Activo</span>
                        ) : (
                          <span className="badge bg-secondary-subtle text-secondary">Inactivo</span>
                        )}
                      </td>
                      <td>{u.ticketsActivos}</td>
                      <td className="text-end">
                        {u.activo ? (
                          <button className="btn btn-sm btn-outline-danger" onClick={() => cambiarEstado(u, false)}>
                            <i className="bi bi-person-dash me-1"></i>Desactivar
                          </button>
                        ) : (
                          <button className="btn btn-sm btn-outline-success" onClick={() => cambiarEstado(u, true)}>
                            <i className="bi bi-person-check me-1"></i>Reactivar
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}
    </>
  );
}

import { useEffect, useState, type FormEvent } from 'react';
import { mensajeDeError } from '../api/http';
import { categoriaApi } from '../api/services';
import type { Categoria } from '../api/types';
import { Alerta } from '../components/TicketBadges';

/** CRUD de categorías (solo administradores): crear, listar, renombrar y eliminar. */
export default function Categorias() {
  const [categorias, setCategorias] = useState<Categoria[]>([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [mensajeExito, setMensajeExito] = useState<string | null>(null);
  const [nueva, setNueva] = useState('');
  const [editandoId, setEditandoId] = useState<number | null>(null);
  const [nombreEditado, setNombreEditado] = useState('');

  const cargar = () =>
    categoriaApi
      .listar()
      .then(setCategorias)
      .catch(() => setError('No se pudieron cargar las categorías.'))
      .finally(() => setCargando(false));

  useEffect(() => {
    cargar();
  }, []);

  const avisar = (exito: string | null, err: string | null = null) => {
    setMensajeExito(exito);
    setError(err);
  };

  const crear = async (e: FormEvent) => {
    e.preventDefault();
    if (!nueva.trim()) return;
    try {
      const creada = await categoriaApi.crear(nueva);
      setNueva('');
      avisar(`Categoría "${creada.nombre}" creada.`);
      cargar();
    } catch (err) {
      avisar(null, mensajeDeError(err, 'No se pudo crear la categoría.'));
    }
  };

  const guardarEdicion = async (id: number) => {
    if (!nombreEditado.trim()) return;
    try {
      const actualizada = await categoriaApi.actualizar(id, nombreEditado);
      setEditandoId(null);
      avisar(`Categoría renombrada a "${actualizada.nombre}".`);
      cargar();
    } catch (err) {
      avisar(null, mensajeDeError(err, 'No se pudo actualizar la categoría.'));
    }
  };

  const eliminar = async (c: Categoria) => {
    if (!window.confirm(`¿Eliminar la categoría "${c.nombre}"?`)) return;
    try {
      await categoriaApi.eliminar(c.id);
      avisar(`Categoría "${c.nombre}" eliminada.`);
      cargar();
    } catch (err) {
      avisar(null, mensajeDeError(err, 'No se pudo eliminar la categoría.'));
    }
  };

  return (
    <>
      <div className="mb-4">
        <h4 className="fw-bold mb-0">Categorías</h4>
        <p className="text-muted small mb-0">Clasificación de los tickets. La IA usa esta lista al analizar cada incidencia.</p>
      </div>

      {mensajeExito && <Alerta tipo="success">{mensajeExito}</Alerta>}
      {error && <Alerta tipo="danger">{error}</Alerta>}

      <div className="row g-3">
        <div className="col-lg-4">
          <div className="sh-card p-4">
            <h6 className="fw-bold mb-3"><i className="bi bi-plus-circle me-1"></i>Nueva categoría</h6>
            <form onSubmit={crear} className="d-flex gap-2">
              <input
                className="form-control"
                placeholder="Ej. Impresoras"
                maxLength={80}
                value={nueva}
                onChange={(e) => setNueva(e.target.value)}
                required
              />
              <button className="btn btn-primary" type="submit">Crear</button>
            </form>
          </div>
        </div>

        <div className="col-lg-8">
          <div className="sh-card p-0">
            {cargando ? (
              <p className="text-muted p-4 mb-0">Cargando categorías...</p>
            ) : (
              <div className="table-responsive">
                <table className="table align-middle mb-0 sh-tabla-equipo">
                  <thead>
                    <tr>
                      <th>Nombre</th>
                      <th className="text-end">Acciones</th>
                    </tr>
                  </thead>
                  <tbody>
                    {categorias.map((c) => (
                      <tr key={c.id}>
                        <td>
                          {editandoId === c.id ? (
                            <input
                              className="form-control form-control-sm"
                              maxLength={80}
                              value={nombreEditado}
                              autoFocus
                              onChange={(e) => setNombreEditado(e.target.value)}
                              onKeyUp={(e) => e.key === 'Enter' && guardarEdicion(c.id)}
                            />
                          ) : (
                            <span className="fw-semibold">{c.nombre}</span>
                          )}
                        </td>
                        <td className="text-end text-nowrap">
                          {editandoId === c.id ? (
                            <>
                              <button className="btn btn-sm btn-primary me-1" onClick={() => guardarEdicion(c.id)}>Guardar</button>
                              <button className="btn btn-sm btn-outline-secondary" onClick={() => setEditandoId(null)}>Cancelar</button>
                            </>
                          ) : (
                            <>
                              <button
                                className="btn btn-sm btn-outline-secondary me-1"
                                onClick={() => {
                                  setEditandoId(c.id);
                                  setNombreEditado(c.nombre);
                                }}
                              >
                                <i className="bi bi-pencil me-1"></i>Editar
                              </button>
                              <button className="btn btn-sm btn-outline-danger" onClick={() => eliminar(c)}>
                                <i className="bi bi-trash me-1"></i>Eliminar
                              </button>
                            </>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>
      </div>
    </>
  );
}

import { useCallback, useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ticketApi } from '../api/services';
import type { Ticket } from '../api/types';
import { EstadoBadge, KpiCard, PrioridadChip } from '../components/TicketBadges';

export default function Bandeja() {
  const navigate = useNavigate();
  // `tickets` (todos) alimenta los KPIs; `ticketsFiltrados` viene del endpoint /buscar.
  const [tickets, setTickets] = useState<Ticket[]>([]);
  const [ticketsFiltrados, setTicketsFiltrados] = useState<Ticket[]>([]);
  const [cargando, setCargando] = useState(true);
  const [filtroEstado, setFiltroEstado] = useState('');
  const [filtroPrioridad, setFiltroPrioridad] = useState('');
  const [texto, setTexto] = useState('');
  const [textoBuscado, setTextoBuscado] = useState('');

  // Espera a que el usuario deje de escribir antes de consultar al backend.
  useEffect(() => {
    const t = setTimeout(() => setTextoBuscado(texto), 350);
    return () => clearTimeout(t);
  }, [texto]);

  const cargarKpis = useCallback(() => {
    ticketApi.listar().then(setTickets).catch(() => {});
  }, []);

  const buscar = useCallback(() => {
    setCargando(true);
    ticketApi
      .buscar({ estado: filtroEstado, prioridad: filtroPrioridad, texto: textoBuscado })
      .then(setTicketsFiltrados)
      .catch(() => setTicketsFiltrados([]))
      .finally(() => setCargando(false));
  }, [filtroEstado, filtroPrioridad, textoBuscado]);

  useEffect(cargarKpis, [cargarKpis]);
  useEffect(buscar, [buscar]);

  const cargar = () => {
    cargarKpis();
    buscar();
  };

  const kpis = useMemo(
    () => ({
      abiertos: tickets.filter((t) => t.estado === 'NUEVO' || t.estado === 'EN_PROGRESO').length,
      urgentes: tickets.filter((t) => (t.prioridad === 'ALTA' || t.prioridad === 'CRITICA') && t.estado !== 'CERRADO').length,
      vencidos: tickets.filter((t) => t.vencido).length,
      sinAsignar: tickets.filter((t) => !t.tecnicoAsignado && t.estado !== 'CERRADO').length,
      resueltos: tickets.filter((t) => t.estado === 'RESUELTO' || t.estado === 'CERRADO').length,
    }),
    [tickets]
  );

  return (
    <>
      <div className="d-flex justify-content-between align-items-center mb-4">
        <div>
          <h4 className="fw-bold mb-0">Bandeja de tickets</h4>
          <p className="text-muted small mb-0">Vista general de todas las incidencias reportadas.</p>
        </div>
        <button className="btn btn-outline-secondary btn-sm" onClick={cargar}>
          <i className="bi bi-arrow-clockwise me-1"></i>Refrescar
        </button>
      </div>

      <div className="row row-cols-2 row-cols-md-5 g-3 mb-4">
        <div className="col"><KpiCard icono="bi-inbox" color="primary" valor={kpis.abiertos} etiqueta="Abiertos" /></div>
        <div className="col"><KpiCard icono="bi-exclamation-triangle" color="danger" valor={kpis.urgentes} etiqueta="Urgentes (alta/crítica)" /></div>
        <div className="col"><KpiCard icono="bi-alarm" color="danger" valor={kpis.vencidos} etiqueta="Vencidos (SLA)" /></div>
        <div className="col"><KpiCard icono="bi-person-dash" color="warning" valor={kpis.sinAsignar} etiqueta="Sin asignar" /></div>
        <div className="col"><KpiCard icono="bi-check-circle" color="success" valor={kpis.resueltos} etiqueta="Resueltos" /></div>
      </div>

      <div className="sh-card p-3">
        <div className="row mb-3 g-2 align-items-center">
          <div className="col-12 col-md-4">
            <div className="input-group input-group-sm">
              <span className="input-group-text bg-white"><i className="bi bi-search"></i></span>
              <input
                className="form-control"
                placeholder="Buscar en título o descripción..."
                value={texto}
                onChange={(e) => setTexto(e.target.value)}
              />
            </div>
          </div>
          <div className="col-auto">
            <select className="form-select form-select-sm" value={filtroEstado} onChange={(e) => setFiltroEstado(e.target.value)}>
              <option value="">Todos los estados</option>
              <option value="NUEVO">Nuevo</option>
              <option value="EN_PROGRESO">En progreso</option>
              <option value="RESUELTO">Resuelto</option>
              <option value="CERRADO">Cerrado</option>
            </select>
          </div>
          <div className="col-auto">
            <select className="form-select form-select-sm" value={filtroPrioridad} onChange={(e) => setFiltroPrioridad(e.target.value)}>
              <option value="">Todas las prioridades</option>
              <option value="BAJA">Baja</option>
              <option value="MEDIA">Media</option>
              <option value="ALTA">Alta</option>
              <option value="CRITICA">Crítica</option>
            </select>
          </div>
          <div className="col-auto ms-auto text-muted small">{ticketsFiltrados.length} ticket(s)</div>
        </div>

        {cargando ? (
          <p className="text-muted mb-0 py-3 text-center">Cargando tickets...</p>
        ) : ticketsFiltrados.length === 0 ? (
          <p className="text-muted mb-0 py-3 text-center">No hay tickets que coincidan con los filtros.</p>
        ) : (
          <div className="table-responsive">
            <table className="table sh-table align-middle mb-0">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Título</th>
                  <th>Categoría</th>
                  <th>Prioridad</th>
                  <th>Estado</th>
                  <th>Técnico</th>
                </tr>
              </thead>
              <tbody>
                {ticketsFiltrados.map((t) => (
                  <tr key={t.id} className="sh-row" onClick={() => navigate(`/tickets/${t.id}`)}>
                    <td className="text-muted">#{t.id}</td>
                    <td className="fw-semibold">
                      {t.titulo}
                      {t.vencido && (
                        <span className="badge bg-danger-subtle text-danger ms-1" title="Superó el tiempo de resolución del SLA">
                          <i className="bi bi-alarm"></i> Vencido
                        </span>
                      )}
                    </td>
                    <td>{t.categoria || '—'}</td>
                    <td><PrioridadChip prioridad={t.prioridad} /></td>
                    <td><EstadoBadge estado={t.estado} /></td>
                    <td>
                      {t.tecnicoAsignado ? (
                        <span className="d-inline-flex align-items-center gap-1">
                          <span className="sh-avatar-sm">{t.tecnicoAsignado.charAt(0)}</span>
                          {t.tecnicoAsignado}
                        </span>
                      ) : (
                        <span className="text-muted small">Sin asignar</span>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </>
  );
}

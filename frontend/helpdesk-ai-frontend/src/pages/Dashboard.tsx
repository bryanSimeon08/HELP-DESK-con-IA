import { useEffect, useState, type CSSProperties } from 'react';
import { dashboardApi } from '../api/services';
import type { Conteo, DashboardResumen } from '../api/types';
import { KpiCard } from '../components/TicketBadges';

const COLOR_ESTADO: Record<string, string> = {
  NUEVO: '#64748b',
  EN_PROGRESO: '#0369a1',
  RESUELTO: '#16a34a',
  CERRADO: '#1e293b',
};

function Barras({ datos, claseColor, colorPor }: { datos: Conteo[]; claseColor?: string; colorPor?: (etiqueta: string) => string }) {
  const max = Math.max(...datos.map((c) => c.cantidad), 1);
  return (
    <>
      {datos.map((c) => (
        <div key={c.etiqueta} className="sh-bar-row">
          <span className="sh-bar-label">{c.etiqueta}</span>
          <div className="sh-bar-track">
            <div
              className={`sh-bar-fill ${claseColor ?? ''}`}
              style={{ width: `${(c.cantidad / max) * 100}%`, background: colorPor?.(c.etiqueta) }}
            ></div>
          </div>
          <span className="sh-bar-value">{c.cantidad}</span>
        </div>
      ))}
    </>
  );
}

export default function Dashboard() {
  const [resumen, setResumen] = useState<DashboardResumen | null>(null);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    dashboardApi
      .resumen()
      .then(setResumen)
      .catch(() => setError('No se pudo cargar el dashboard.'))
      .finally(() => setCargando(false));
  }, []);

  return (
    <>
      <div className="mb-4">
        <h4 className="fw-bold mb-0">Dashboard</h4>
        <p className="text-muted small mb-0">Indicadores generales de la operación de soporte.</p>
      </div>

      {cargando ? (
        <p className="text-muted">Cargando indicadores...</p>
      ) : error ? (
        <div className="alert alert-danger">{error}</div>
      ) : (
        resumen && (
          <>
            <div className="row row-cols-2 row-cols-md-3 row-cols-xl-6 g-3 mb-4">
              <div className="col"><KpiCard icono="bi-ticket-detailed" color="primary" valor={resumen.totalTickets} etiqueta="Tickets totales" /></div>
              <div className="col"><KpiCard icono="bi-inbox" color="info" valor={resumen.ticketsAbiertos} etiqueta="Abiertos" /></div>
              <div className="col"><KpiCard icono="bi-check-circle" color="success" valor={resumen.ticketsResueltos} etiqueta="Resueltos" /></div>
              <div className="col"><KpiCard icono="bi-alarm" color="danger" valor={resumen.ticketsVencidos} etiqueta="Vencidos (SLA)" /></div>
              <div className="col"><KpiCard icono="bi-clock-history" color="warning" valor={`${resumen.tiempoPromedioResolucionHoras}h`} etiqueta="Tiempo prom. resolución" /></div>
              <div className="col">
                <KpiCard
                  icono="bi-star-fill"
                  color="warning"
                  valor={resumen.calificacionSatisfaccionPromedio ?? '—'}
                  etiqueta={`Satisfacción (${resumen.totalCalificaciones} calif.)`}
                />
              </div>
            </div>

            <div className="row g-3 mb-4">
              <div className="col-md-6">
                <div className="sh-card sh-card-hover p-4 h-100">
                  <h6 className="fw-bold mb-3"><i className="bi bi-bar-chart me-1"></i>Tickets por estado</h6>
                  <Barras datos={resumen.porEstado} colorPor={(e) => COLOR_ESTADO[e] ?? '#94a3b8'} />
                </div>
              </div>

              <div className="col-md-6">
                <div className="sh-card sh-card-hover p-4 h-100">
                  <h6 className="fw-bold mb-3"><i className="bi bi-tags me-1"></i>Tickets por categoría</h6>
                  {resumen.porCategoria.length === 0 && <p className="text-muted small mb-0">Sin categorías asignadas todavía.</p>}
                  <Barras datos={resumen.porCategoria} claseColor="bg-primary" />
                </div>
              </div>

              <div className="col-md-6">
                <div className="sh-card sh-card-hover p-4 h-100">
                  <h6 className="fw-bold mb-3"><i className="bi bi-people me-1"></i>Carga por técnico</h6>
                  {resumen.cargaPorTecnico.length === 0 && <p className="text-muted small mb-0">Todavía no hay tickets asignados.</p>}
                  <Barras datos={resumen.cargaPorTecnico} claseColor="bg-info" />
                  <p className="text-muted small mt-2 mb-0">
                    <i className="bi bi-person-dash me-1"></i>{resumen.ticketsSinAsignar} ticket(s) sin asignar
                  </p>
                </div>
              </div>

              <div className="col-md-6">
                <div className="sh-card p-4 h-100 sh-ia-panel">
                  <h6 className="fw-bold mb-3"><i className="bi bi-stars me-1"></i>Efectividad de la IA</h6>

                  <div className="d-flex flex-column align-items-center mb-3">
                    <div className="sh-donut mb-2" style={{ '--sh-donut-value': resumen.iaPorcentajeEfectividad } as CSSProperties}>
                      <div className="sh-donut-label">
                        <div className="fw-bold fs-4 brand-font">{resumen.iaPorcentajeEfectividad}%</div>
                      </div>
                    </div>
                    <p className="text-muted small mb-0 text-center">de las sugerencias evaluadas fueron aceptadas sin corrección</p>
                  </div>

                  <div className="d-flex justify-content-around text-center">
                    <div>
                      <div className="fw-bold text-success">{resumen.iaAceptados}</div>
                      <div className="small text-muted">Aceptadas</div>
                    </div>
                    <div>
                      <div className="fw-bold text-secondary">{resumen.iaCorregidos}</div>
                      <div className="small text-muted">Corregidas</div>
                    </div>
                    <div>
                      <div className="fw-bold text-warning">{resumen.iaPendientes}</div>
                      <div className="small text-muted">Pendientes</div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </>
        )
      )}
    </>
  );
}

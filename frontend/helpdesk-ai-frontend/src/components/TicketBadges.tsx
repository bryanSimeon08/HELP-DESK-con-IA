import type { EstadoTicket, PrioridadTicket } from '../api/types';

const CLASE_ESTADO: Record<EstadoTicket, string> = {
  NUEVO: 'sh-badge-nuevo',
  EN_PROGRESO: 'sh-badge-progreso',
  RESUELTO: 'sh-badge-resuelto',
  CERRADO: 'sh-badge-cerrado',
};

const CLASE_PRIORIDAD: Record<PrioridadTicket, string> = {
  BAJA: 'sh-chip-baja',
  MEDIA: 'sh-chip-media',
  ALTA: 'sh-chip-alta',
  CRITICA: 'sh-chip-critica',
};

export function EstadoBadge({ estado }: { estado: EstadoTicket }) {
  return <span className={`badge sh-badge-estado ${CLASE_ESTADO[estado]}`}>{estado}</span>;
}

export function PrioridadChip({ prioridad, icono = false }: { prioridad: PrioridadTicket; icono?: boolean }) {
  return (
    <span className={`sh-chip ${CLASE_PRIORIDAD[prioridad]}`}>
      {icono && <i className="bi bi-flag-fill"></i>}
      {prioridad}
    </span>
  );
}

export function KpiCard({ icono, color, valor, etiqueta }: { icono: string; color: string; valor: string | number; etiqueta: string }) {
  return (
    <div className="sh-kpi">
      <div className={`sh-kpi-icon bg-${color} bg-opacity-10 text-${color}`}>
        <i className={`bi ${icono}`}></i>
      </div>
      <div>
        <div className="sh-kpi-value">{valor}</div>
        <div className="sh-kpi-label">{etiqueta}</div>
      </div>
    </div>
  );
}

export function Alerta({ tipo, children }: { tipo: 'success' | 'danger'; children: React.ReactNode }) {
  const icono = tipo === 'success' ? 'bi-check-circle-fill' : 'bi-exclamation-triangle-fill';
  return (
    <div className={`alert alert-${tipo} py-2 d-flex align-items-center gap-2`}>
      <i className={`bi ${icono}`}></i>
      {children}
    </div>
  );
}

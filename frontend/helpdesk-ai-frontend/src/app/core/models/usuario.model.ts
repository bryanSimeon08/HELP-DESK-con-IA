export type Rol = 'ADMIN' | 'TECNICO';

/** UsuarioResponse de la API (equipo y "Mi cuenta"). */
export interface Usuario {
  id: number;
  nombre: string;
  email: string;
  rol: Rol;
  activo: boolean;
  ticketsActivos: number;
}

export interface CrearUsuarioRequest {
  nombre: string;
  email: string;
  password: string;
  confirmarPassword: string;
  rol: Rol;
}

export interface Categoria {
  id: number;
  nombre: string;
}

export interface Conteo {
  etiqueta: string;
  cantidad: number;
}

export interface DashboardResumen {
  totalTickets: number;
  ticketsAbiertos: number;
  ticketsResueltos: number;
  ticketsSinAsignar: number;
  ticketsVencidos: number;
  tiempoPromedioResolucionHoras: number;
  calificacionSatisfaccionPromedio: number | null;
  totalCalificaciones: number;
  porEstado: Conteo[];
  porPrioridad: Conteo[];
  porCategoria: Conteo[];
  cargaPorTecnico: Conteo[];
  iaAceptados: number;
  iaCorregidos: number;
  iaPendientes: number;
  iaPorcentajeEfectividad: number;
}

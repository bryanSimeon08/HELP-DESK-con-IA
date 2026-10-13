export type Rol = 'ADMIN' | 'TECNICO';
export type EstadoTicket = 'NUEVO' | 'EN_PROGRESO' | 'RESUELTO' | 'CERRADO';
export type PrioridadTicket = 'BAJA' | 'MEDIA' | 'ALTA' | 'CRITICA';
export type AutorTipo = 'SOLICITANTE' | 'TECNICO' | 'IA';
export type FeedbackIa = 'ACEPTADO' | 'CORREGIDO' | 'PENDIENTE';

export interface LoginRequest {
  email: string;
  password: string;
}

export interface LoginResponse {
  token: string;
  tipo: 'Bearer';
  expiraEnSegundos: number;
  refreshToken: string;
  email: string;
  rol: Rol;
}

export interface Ticket {
  id: number;
  titulo: string;
  descripcion: string;
  categoria: string | null;
  prioridad: PrioridadTicket;
  estado: EstadoTicket;
  tecnicoAsignado: string | null;
  codigoSeguimiento: string;
  fechaCreacion: string;
  fechaActualizacion: string;
  slaVencimiento: string | null;
  vencido: boolean;
  calificacionSatisfaccion: number | null;
  comentarioSatisfaccion: string | null;
}

export interface CrearTicketRequest {
  nombreSolicitante: string;
  emailSolicitante: string;
  telefonoSolicitante?: string;
  titulo: string;
  descripcion: string;
  categoriaId?: number | null;
}

export interface CambiarEstadoRequest {
  nuevoEstado: EstadoTicket;
  comentarioSolucion?: string;
}

export interface Comentario {
  id: number;
  ticketId: number;
  autorTipo: AutorTipo;
  mensaje: string;
  fecha: string;
}

export interface AnalisisIa {
  ticketId: number;
  categoriaSugerida: string | null;
  prioridadSugerida: PrioridadTicket | null;
  resumen: string | null;
  confianza: number | null;
  feedbackTecnico: FeedbackIa;
  fechaAnalisis: string;
}

export interface Adjunto {
  id: number;
  ticketId: number;
  nombreArchivo: string;
  url: string;
  fechaSubida: string;
}

export interface Categoria {
  id: number;
  nombre: string;
}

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
  rol: Rol;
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

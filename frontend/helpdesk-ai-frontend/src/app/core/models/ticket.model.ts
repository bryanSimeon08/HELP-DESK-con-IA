// Interfaces "espejo" de los DTO de Spring Boot (TicketResponse, ComentarioResponse...).
// Describen exactamente el JSON que devuelve la API.

export type EstadoTicket = 'NUEVO' | 'EN_PROGRESO' | 'RESUELTO' | 'CERRADO';
export type PrioridadTicket = 'BAJA' | 'MEDIA' | 'ALTA' | 'CRITICA';
export type AutorTipo = 'SOLICITANTE' | 'TECNICO' | 'IA';
export type FeedbackIa = 'ACEPTADO' | 'CORREGIDO' | 'PENDIENTE';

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
  categoriaId: number | null;
  /** Consentimiento de la política de privacidad (Ley 29733). */
  aceptaPrivacidad: boolean;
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
  fecha: string | null;
}

export interface Adjunto {
  id: number;
  ticketId: number;
  nombreArchivo: string;
  url: string;
  fechaSubida: string | null;
}

export interface AnalisisIa {
  ticketId: number;
  categoriaSugerida: string | null;
  prioridadSugerida: PrioridadTicket | null;
  resumen: string | null;
  confianza: number | null;
  feedbackTecnico: FeedbackIa;
  fechaAnalisis: string | null;
}

/** A qué estados se puede pasar desde cada uno (las mismas reglas que valida el backend). */
export const TRANSICIONES: Record<EstadoTicket, EstadoTicket[]> = {
  NUEVO: ['EN_PROGRESO', 'RESUELTO', 'CERRADO'],
  EN_PROGRESO: ['RESUELTO', 'CERRADO'],
  RESUELTO: ['EN_PROGRESO', 'CERRADO'],
  CERRADO: [],
};

import { Service, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export type EstadoTicket = 'NUEVO' | 'EN_PROGRESO' | 'RESUELTO' | 'CERRADO';
export type PrioridadTicket = 'BAJA' | 'MEDIA' | 'ALTA' | 'CRITICA';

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

export interface AsignarTecnicoRequest {
  tecnicoId: number;
}

export interface CambiarEstadoRequest {
  nuevoEstado: EstadoTicket;
  comentarioSolucion?: string;
}

export type AutorTipo = 'SOLICITANTE' | 'TECNICO' | 'IA';

export interface Comentario {
  id: number;
  ticketId: number;
  autorTipo: AutorTipo;
  mensaje: string;
  fecha: string;
}

export type FeedbackIa = 'ACEPTADO' | 'CORREGIDO' | 'PENDIENTE';

export interface AnalisisIa {
  ticketId: number;
  categoriaSugerida: string | null;
  prioridadSugerida: PrioridadTicket | null;
  resumen: string | null;
  confianza: number | null;
  feedbackTecnico: FeedbackIa;
  fechaAnalisis: string;
}

@Service()
export class TicketService {
  private readonly base = `${environment.apiUrl}/tickets`;
  private http = inject(HttpClient);

  crear(request: CrearTicketRequest): Observable<Ticket> {
    return this.http.post<Ticket>(this.base, request);
  }

  seguimiento(codigo: string): Observable<Ticket> {
    return this.http.get<Ticket>(`${this.base}/seguimiento/${codigo}`);
  }

  listar(): Observable<Ticket[]> {
    return this.http.get<Ticket[]>(this.base);
  }

  obtener(id: number): Observable<Ticket> {
    return this.http.get<Ticket>(`${this.base}/${id}`);
  }

  asignarTecnico(id: number, request: AsignarTecnicoRequest): Observable<Ticket> {
    return this.http.put<Ticket>(`${this.base}/${id}/asignar`, request);
  }

  tomarTicket(id: number): Observable<Ticket> {
    return this.http.put<Ticket>(`${this.base}/${id}/tomar`, {});
  }

  cambiarEstado(id: number, request: CambiarEstadoRequest): Observable<Ticket> {
    return this.http.put<Ticket>(`${this.base}/${id}/estado`, request);
  }

  // ---------- Chat: staff (JWT) ----------

  listarComentarios(id: number): Observable<Comentario[]> {
    return this.http.get<Comentario[]>(`${this.base}/${id}/comentarios`);
  }

  comentar(id: number, mensaje: string): Observable<Comentario> {
    return this.http.post<Comentario>(`${this.base}/${id}/comentarios`, { mensaje });
  }

  // ---------- Chat: solicitante (público, vía código de seguimiento) ----------

  listarComentariosPublico(codigo: string): Observable<Comentario[]> {
    return this.http.get<Comentario[]>(`${this.base}/seguimiento/${codigo}/comentarios`);
  }

  comentarPublico(codigo: string, mensaje: string): Observable<Comentario> {
    return this.http.post<Comentario>(`${this.base}/seguimiento/${codigo}/comentarios`, { mensaje });
  }

  obtenerAnalisisIa(id: number): Observable<AnalisisIa> {
    return this.http.get<AnalisisIa>(`${this.base}/${id}/analisis-ia`);
  }

  reanalizarIa(id: number): Observable<AnalisisIa> {
    return this.http.post<AnalisisIa>(`${this.base}/${id}/analizar-ia`, {});
  }

  enviarFeedbackIa(id: number, feedback: 'ACEPTADO' | 'CORREGIDO'): Observable<AnalisisIa> {
    return this.http.put<AnalisisIa>(`${this.base}/${id}/analisis-ia/feedback`, { feedback });
  }

  calificarSatisfaccion(codigo: string, calificacion: number, comentario?: string): Observable<Ticket> {
    return this.http.put<Ticket>(`${this.base}/seguimiento/${codigo}/satisfaccion`, { calificacion, comentario });
  }
}

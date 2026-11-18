import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  AnalisisIa,
  CambiarEstadoRequest,
  Comentario,
  CrearTicketRequest,
  EstadoTicket,
  PrioridadTicket,
  Ticket,
} from '../models/ticket.model';

export interface FiltrosTickets {
  estado?: EstadoTicket | '';
  prioridad?: PrioridadTicket | '';
  texto?: string;
}

/**
 * Todas las llamadas a /api/tickets viven aquí. Cada método devuelve un Observable tipado:
 * la petición sale cuando alguien se suscribe. El token lo agrega authInterceptor.
 */
@Injectable({ providedIn: 'root' })
export class TicketService {
  private readonly http = inject(HttpClient);
  readonly url = `${environment.apiUrl}/tickets`;

  // ---------- Públicos (solicitante, sin login) ----------

  crear(request: CrearTicketRequest): Observable<Ticket> {
    return this.http.post<Ticket>(this.url, request);
  }

  seguimiento(codigo: string): Observable<Ticket> {
    return this.http.get<Ticket>(`${this.url}/seguimiento/${codigo}`);
  }

  comentariosPublicos(codigo: string): Observable<Comentario[]> {
    return this.http.get<Comentario[]>(`${this.url}/seguimiento/${codigo}/comentarios`);
  }

  comentarPublico(codigo: string, mensaje: string): Observable<Comentario> {
    return this.http.post<Comentario>(`${this.url}/seguimiento/${codigo}/comentarios`, { mensaje });
  }

  calificar(codigo: string, calificacion: number, comentario?: string): Observable<Ticket> {
    return this.http.put<Ticket>(`${this.url}/seguimiento/${codigo}/satisfaccion`, { calificacion, comentario });
  }

  // ---------- Personal (JWT) ----------

  /** URL y parámetros de la búsqueda, para usarlos con httpResource en la bandeja. */
  peticionBusqueda(filtros: FiltrosTickets): { url: string; params: Record<string, string> } {
    const params: Record<string, string> = {};
    if (filtros.estado) params['estado'] = filtros.estado;
    if (filtros.prioridad) params['prioridad'] = filtros.prioridad;
    if (filtros.texto?.trim()) params['texto'] = filtros.texto.trim();
    return { url: `${this.url}/buscar`, params };
  }

  buscar(filtros: FiltrosTickets): Observable<Ticket[]> {
    const { url, params } = this.peticionBusqueda(filtros);
    return this.http.get<Ticket[]>(url, { params: new HttpParams({ fromObject: params }) });
  }

  listar(): Observable<Ticket[]> {
    return this.http.get<Ticket[]>(this.url);
  }

  obtener(id: number): Observable<Ticket> {
    return this.http.get<Ticket>(`${this.url}/${id}`);
  }

  tomar(id: number): Observable<Ticket> {
    return this.http.put<Ticket>(`${this.url}/${id}/tomar`, {});
  }

  asignar(id: number, tecnicoId: number): Observable<Ticket> {
    return this.http.put<Ticket>(`${this.url}/${id}/asignar`, { tecnicoId });
  }

  cambiarEstado(id: number, request: CambiarEstadoRequest): Observable<Ticket> {
    return this.http.put<Ticket>(`${this.url}/${id}/estado`, request);
  }

  comentarios(id: number): Observable<Comentario[]> {
    return this.http.get<Comentario[]>(`${this.url}/${id}/comentarios`);
  }

  comentar(id: number, mensaje: string): Observable<Comentario> {
    return this.http.post<Comentario>(`${this.url}/${id}/comentarios`, { mensaje });
  }

  analisisIa(id: number): Observable<AnalisisIa> {
    return this.http.get<AnalisisIa>(`${this.url}/${id}/analisis-ia`);
  }

  reanalizar(id: number): Observable<AnalisisIa> {
    return this.http.post<AnalisisIa>(`${this.url}/${id}/analizar-ia`, {});
  }

  feedbackIa(id: number, feedback: 'ACEPTADO' | 'CORREGIDO'): Observable<AnalisisIa> {
    return this.http.put<AnalisisIa>(`${this.url}/${id}/analisis-ia/feedback`, { feedback });
  }
}

import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Adjunto } from '../models/ticket.model';

/** Adjuntos de un ticket: el personal por id (JWT) y el solicitante por código de seguimiento. */
@Injectable({ providedIn: 'root' })
export class AdjuntoService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/tickets`;

  listarPorTicket(id: number): Observable<Adjunto[]> {
    return this.http.get<Adjunto[]>(`${this.url}/${id}/adjuntos`);
  }

  subir(id: number, archivo: File): Observable<Adjunto> {
    return this.http.post<Adjunto>(`${this.url}/${id}/adjuntos`, this.formData(archivo));
  }

  listarPorCodigo(codigo: string): Observable<Adjunto[]> {
    return this.http.get<Adjunto[]>(`${this.url}/seguimiento/${codigo}/adjuntos`);
  }

  subirPorCodigo(codigo: string, archivo: File): Observable<Adjunto> {
    return this.http.post<Adjunto>(`${this.url}/seguimiento/${codigo}/adjuntos`, this.formData(archivo));
  }

  private formData(archivo: File): FormData {
    const datos = new FormData();
    datos.append('archivo', archivo);
    return datos;
  }
}

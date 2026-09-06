import { Service, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface Adjunto {
  id: number;
  ticketId: number;
  nombreArchivo: string;
  url: string;
  fechaSubida: string;
}

@Service()
export class AdjuntoService {
  private readonly base = `${environment.apiUrl}/tickets`;
  private http = inject(HttpClient);

  listarPorTicket(id: number): Observable<Adjunto[]> {
    return this.http.get<Adjunto[]>(`${this.base}/${id}/adjuntos`);
  }

  subir(id: number, archivo: File): Observable<Adjunto> {
    const formData = new FormData();
    formData.append('archivo', archivo);
    return this.http.post<Adjunto>(`${this.base}/${id}/adjuntos`, formData);
  }

  listarPorCodigo(codigo: string): Observable<Adjunto[]> {
    return this.http.get<Adjunto[]>(`${this.base}/seguimiento/${codigo}/adjuntos`);
  }

  subirPorCodigo(codigo: string, archivo: File): Observable<Adjunto> {
    const formData = new FormData();
    formData.append('archivo', archivo);
    return this.http.post<Adjunto>(`${this.base}/seguimiento/${codigo}/adjuntos`, formData);
  }
}

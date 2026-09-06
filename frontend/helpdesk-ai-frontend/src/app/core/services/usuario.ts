import { Service, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface Usuario {
  id: number;
  nombre: string;
  email: string;
  rol: 'ADMIN' | 'TECNICO';
  activo: boolean;
  ticketsActivos: number;
}

export interface CrearUsuarioRequest {
  nombre: string;
  email: string;
  password: string;
  rol: 'ADMIN' | 'TECNICO';
}

@Service()
export class UsuarioService {
  private readonly base = `${environment.apiUrl}/usuarios`;
  private http = inject(HttpClient);

  listarTecnicos(): Observable<Usuario[]> {
    return this.http.get<Usuario[]>(`${this.base}/tecnicos`);
  }

  listarTodos(): Observable<Usuario[]> {
    return this.http.get<Usuario[]>(this.base);
  }

  crear(request: CrearUsuarioRequest): Observable<Usuario> {
    return this.http.post<Usuario>(this.base, request);
  }

  cambiarEstado(id: number, activo: boolean): Observable<Usuario> {
    return this.http.put<Usuario>(`${this.base}/${id}/estado`, { activo });
  }
}

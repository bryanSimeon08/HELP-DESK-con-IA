import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  CambiarClaveRequest,
  Categoria,
  CrearUsuarioRequest,
  EditarUsuarioRequest,
  FijarClaveRequest,
  Usuario,
} from '../models/usuario.model';

/** Categorías (lectura pública, cambios solo ADMIN). */
@Injectable({ providedIn: 'root' })
export class CategoriaService {
  private readonly http = inject(HttpClient);
  readonly url = `${environment.apiUrl}/categorias`;

  listar(): Observable<Categoria[]> {
    return this.http.get<Categoria[]>(this.url);
  }

  crear(nombre: string): Observable<Categoria> {
    return this.http.post<Categoria>(this.url, { nombre });
  }

  actualizar(id: number, nombre: string): Observable<Categoria> {
    return this.http.put<Categoria>(`${this.url}/${id}`, { nombre });
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}

/** Equipo de técnicos y administradores (solo ADMIN), y el perfil propio (cualquier usuario). */
@Injectable({ providedIn: 'root' })
export class UsuarioService {
  private readonly http = inject(HttpClient);
  readonly url = `${environment.apiUrl}/usuarios`;
  readonly urlPerfil = `${environment.apiUrl}/perfil`;

  listarTodos(): Observable<Usuario[]> {
    return this.http.get<Usuario[]>(this.url);
  }

  listarTecnicos(): Observable<Usuario[]> {
    return this.http.get<Usuario[]>(`${this.url}/tecnicos`);
  }

  crear(request: CrearUsuarioRequest): Observable<Usuario> {
    return this.http.post<Usuario>(this.url, request);
  }

  cambiarEstado(id: number, activo: boolean): Observable<Usuario> {
    return this.http.put<Usuario>(`${this.url}/${id}/estado`, { activo });
  }

  editar(id: number, request: EditarUsuarioRequest): Observable<Usuario> {
    return this.http.put<Usuario>(`${this.url}/${id}`, request);
  }

  /** Contraseña nueva para otra cuenta: la desbloquea y cierra sus sesiones (204). */
  fijarClave(id: number, request: FijarClaveRequest): Observable<void> {
    return this.http.put<void>(`${this.url}/${id}/clave`, request);
  }

  /** Cambia la contraseña propia: el servidor cierra las demás sesiones y conserva esta (204). */
  cambiarMiClave(request: CambiarClaveRequest): Observable<void> {
    return this.http.put<void>(`${this.urlPerfil}/clave`, request);
  }
}

/** Indicadores del dashboard (solo ADMIN). La página los lee con httpResource(urlResumen). */
@Injectable({ providedIn: 'root' })
export class DashboardService {
  readonly urlResumen = `${environment.apiUrl}/dashboard/resumen`;
}

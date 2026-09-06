import { Service, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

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

@Service()
export class DashboardService {
  private http = inject(HttpClient);

  resumen(): Observable<DashboardResumen> {
    return this.http.get<DashboardResumen>(`${environment.apiUrl}/dashboard/resumen`);
  }
}

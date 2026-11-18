import { httpResource } from '@angular/common/http';
import { Component, computed, inject } from '@angular/core';
import { DashboardResumen } from '../../../core/models/usuario.model';
import { DashboardService } from '../../../core/services/administracion.service';
import { mensajeError } from '../../../core/utils/mensaje-error';
import { KpiCard } from '../../../shared/kpi-card/kpi-card';
import { Panel } from '../../../shared/panel/panel';
import { Barras } from './barras';

/** Indicadores de la operación (solo ADMIN). Un httpResource y sus 4 estados. */
@Component({
  selector: 'app-dashboard',
  imports: [KpiCard, Panel, Barras],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss',
})
export class Dashboard {
  private readonly url = inject(DashboardService).urlResumen;

  protected readonly resumen = httpResource<DashboardResumen>(() => this.url);

  protected readonly error = computed(() =>
    this.resumen.error() ? mensajeError(this.resumen.error(), 'No se pudo cargar el dashboard.') : '',
  );

  /** Colores de las barras por estado (los mismos de los badges). */
  protected readonly coloresEstado: Record<string, string> = {
    NUEVO: '#64748b',
    EN_PROGRESO: '#1d4ed8',
    RESUELTO: '#16a34a',
    CERRADO: '#1e293b',
  };
}

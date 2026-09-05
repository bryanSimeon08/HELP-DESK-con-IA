import { Component, OnInit, inject, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { DashboardResumen, DashboardService } from '../../core/services/dashboard';

@Component({
  imports: [CommonModule],
  selector: 'app-dashboard',
  styleUrl: './dashboard.scss',
  templateUrl: './dashboard.html',
})
export class Dashboard implements OnInit {
  private dashboardService = inject(DashboardService);

  resumen = signal<DashboardResumen | null>(null);
  cargando = signal(true);
  error = signal<string | null>(null);

  maxPorEstado = computed(() => this.maxDe(this.resumen()?.porEstado));
  maxPorCategoria = computed(() => this.maxDe(this.resumen()?.porCategoria));
  maxCargaTecnico = computed(() => this.maxDe(this.resumen()?.cargaPorTecnico));

  ngOnInit(): void {
    this.dashboardService.resumen().subscribe({
      next: (r) => {
        this.resumen.set(r);
        this.cargando.set(false);
      },
      error: () => {
        this.error.set('No se pudo cargar el dashboard.');
        this.cargando.set(false);
      },
    });
  }

  private maxDe(lista: { cantidad: number }[] | undefined): number {
    if (!lista || lista.length === 0) return 1;
    return Math.max(...lista.map((c) => c.cantidad), 1);
  }

  colorEstado(etiqueta: string): string {
    switch (etiqueta) {
      case 'NUEVO':
        return '#64748b';
      case 'EN_PROGRESO':
        return '#0369a1';
      case 'RESUELTO':
        return '#16a34a';
      case 'CERRADO':
        return '#1e293b';
      default:
        return '#94a3b8';
    }
  }
}

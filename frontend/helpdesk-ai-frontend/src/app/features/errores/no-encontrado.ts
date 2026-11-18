import { Component, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';

/** 404: ninguna ruta coincide (comodín "**", siempre al final de app.routes.ts). */
@Component({
  selector: 'app-no-encontrado',
  imports: [RouterLink],
  template: `
    <div class="text-center py-5">
      <div class="display-4 fw-bold text-primary mb-2"><i class="bi bi-signpost-split"></i> 404</div>
      <h1 class="h4 fw-bold">Esta página no existe</h1>
      <p class="text-muted mb-4">
        No encontramos <code>{{ url }}</code>. Revisa la dirección o vuelve al inicio.
      </p>
      <div class="d-flex gap-2 justify-content-center flex-wrap">
        <a routerLink="/" class="btn btn-primary"><i class="bi bi-house me-1"></i>Ir al inicio</a>
        <a routerLink="/seguimiento" class="btn btn-outline-secondary">Buscar mi ticket</a>
      </div>
    </div>
  `,
})
export class NoEncontrado {
  protected readonly url = inject(Router).url;
}

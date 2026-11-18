import { Component, input } from '@angular/core';
import { Adjunto } from '../../core/models/ticket.model';

/** Archivos adjuntos del ticket: miniatura si es imagen, ícono si es PDF. */
@Component({
  selector: 'app-adjuntos-lista',
  styleUrl: './adjuntos-lista.scss',
  template: `
    @if (adjuntos().length) {
      <div class="d-flex flex-wrap gap-2 mb-3">
        @for (a of adjuntos(); track a.id) {
          <a class="adjunto" [href]="a.url" target="_blank" rel="noopener" [title]="a.nombreArchivo">
            @if (esImagen(a.nombreArchivo)) {
              <img [src]="a.url" [alt]="a.nombreArchivo" />
            } @else {
              <i class="bi bi-file-earmark-pdf"></i>
            }
            <span class="adjunto__nombre">{{ a.nombreArchivo }}</span>
          </a>
        }
      </div>
    }
  `,
})
export class AdjuntosLista {
  readonly adjuntos = input.required<Adjunto[]>();

  protected esImagen(nombre: string): boolean {
    return /\.(jpe?g|png|webp|gif)$/i.test(nombre);
  }
}

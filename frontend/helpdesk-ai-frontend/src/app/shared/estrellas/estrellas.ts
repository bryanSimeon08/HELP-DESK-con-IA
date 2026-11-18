import { Component, input, model } from '@angular/core';

/**
 * Calificación de 1 a 5 estrellas con enlace en AMBOS sentidos (model()):
 *   <app-estrellas [(valor)]="calificacion" />
 * El padre envía el valor y el hijo le devuelve cada cambio; los dos quedan sincronizados.
 */
@Component({
  selector: 'app-estrellas',
  styleUrl: './estrellas.scss',
  template: `
    <div class="estrellas" [class.estrellas--fijas]="soloLectura()" role="radiogroup" aria-label="Calificación">
      @for (n of [1, 2, 3, 4, 5]; track n) {
        <button type="button" class="estrellas__boton" [disabled]="soloLectura()"
                [attr.aria-label]="n + ' de 5'" [attr.aria-checked]="n === valor()" role="radio"
                (click)="valor.set(n)">
          <i class="bi" [class.bi-star-fill]="n <= valor()" [class.bi-star]="n > valor()"></i>
        </button>
      }
    </div>
  `,
})
export class Estrellas {
  readonly valor = model(0);
  readonly soloLectura = input(false);
}

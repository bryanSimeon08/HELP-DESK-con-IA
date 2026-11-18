import { Component, input } from '@angular/core';

/**
 * Marco reutilizable con título: el PADRE decide el contenido (proyección con ng-content).
 * Lo que lleve el atributo "acciones" va a la derecha del título; el resto, al cuerpo.
 *
 *   <app-panel titulo="Conversación" icono="bi-chat-dots">
 *     <span acciones>En vivo</span>
 *     ...contenido...
 *   </app-panel>
 */
@Component({
  selector: 'app-panel',
  styleUrl: './panel.scss',
  template: `
    <section class="panel" [class.panel--ia]="acento() === 'ia'">
      @if (titulo()) {
        <header class="panel__cabecera">
          <h2 class="panel__titulo"><i class="bi {{ icono() }}"></i> {{ titulo() }}</h2>
          <ng-content select="[acciones]" />
        </header>
      }
      <ng-content />
    </section>
  `,
})
export class Panel {
  readonly titulo = input('');
  readonly icono = input('bi-square');
  /** Franja de color arriba para distinguir el panel (p. ej. el de la IA). */
  readonly acento = input<'ninguno' | 'ia'>('ninguno');
}

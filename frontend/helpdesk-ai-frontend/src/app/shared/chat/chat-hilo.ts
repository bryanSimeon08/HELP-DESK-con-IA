import { Component, ElementRef, effect, input, viewChild } from '@angular/core';
import { AutorTipo, Comentario } from '../../core/models/ticket.model';

const ETIQUETAS: Record<'tecnico' | 'publico', Record<AutorTipo, string>> = {
  tecnico: { IA: 'Asistente IA', TECNICO: 'Técnico', SOLICITANTE: 'Solicitante' },
  publico: { IA: 'Asistente IA', TECNICO: 'Técnico de soporte', SOLICITANTE: 'Tú' },
};

const ICONOS: Record<AutorTipo, string> = {
  IA: 'bi-stars',
  TECNICO: 'bi-person-gear',
  SOLICITANTE: 'bi-person',
};

/**
 * Conversación de un ticket. La misma burbuja sirve para el técnico y el solicitante:
 * solo cambia cómo se nombra a cada autor (input "vista").
 */
@Component({
  selector: 'app-chat-hilo',
  styleUrl: './chat-hilo.scss',
  template: `
    <div class="hilo" #hilo>
      @if (!enVivo()) {
        <p class="hilo__aviso" role="status">
          <span class="spinner-border spinner-border-sm me-2"></span>
          Sin conexión en vivo. Reconectando… los mensajes nuevos aparecerán al volver.
        </p>
      }
      @for (c of comentarios(); track c.id) {
        <div class="mensaje mensaje--{{ c.autorTipo }}">
          <div class="mensaje__autor"><i class="bi {{ iconos[c.autorTipo] }}"></i>{{ etiquetas[vista()][c.autorTipo] }}</div>
          {{ c.mensaje }}
        </div>
      } @empty {
        <p class="text-muted small mb-0">{{ vacio() }}</p>
      }
    </div>
  `,
})
export class ChatHilo {
  readonly comentarios = input.required<Comentario[]>();
  readonly vista = input<'tecnico' | 'publico'>('publico');
  readonly vacio = input('Todavía no hay mensajes.');
  /** false mientras la conexión en vivo está cortada (se muestra un aviso). */
  readonly enVivo = input(true);

  protected readonly etiquetas = ETIQUETAS;
  protected readonly iconos = ICONOS;

  // viewChild: referencia al <div> del hilo para manejar su scroll desde el código.
  private readonly hilo = viewChild.required<ElementRef<HTMLDivElement>>('hilo');

  constructor() {
    // Cada vez que llega un mensaje, se baja al último sin mover el resto de la página.
    effect(() => {
      this.comentarios();
      const div = this.hilo().nativeElement;
      queueMicrotask(() => (div.scrollTop = div.scrollHeight));
    });
  }
}

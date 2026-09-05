import { Component, input } from '@angular/core';

/**
 * Logo de SmartHelp: engranaje minimalista + "S" de speech-bubble, basado
 * en el logo real que nos pasaron. Es SVG (no imagen) para que escale nítido
 * en cualquier tamaño y sirva de base para el favicon.
 *
 * Los 8 dientes del engranaje se generan con @for para no repetir el mismo
 * <rect> ocho veces a mano.
 */
@Component({
  imports: [],
  selector: 'app-logo',
  styleUrl: './logo.scss',
  templateUrl: './logo.html',
})
export class Logo {
  // 'full' = ícono + wordmark. 'mark' = solo el ícono (favicon, avatar, espacios chicos).
  variant = input<'full' | 'mark'>('full');
  height = input<number>(32);

  protected readonly dientes = [0, 45, 90, 135, 180, 225, 270, 315];
}

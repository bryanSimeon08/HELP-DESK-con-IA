import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Ticket, TicketService } from '../../../core/services/ticket';

@Component({
  imports: [FormsModule, CommonModule],
  selector: 'app-seguimiento',
  styleUrl: './seguimiento.scss',
  templateUrl: './seguimiento.html',
})
export class Seguimiento {
  private ticketService = inject(TicketService);

  codigo = '';
  cargando = signal(false);
  error = signal<string | null>(null);
  ticket = signal<Ticket | null>(null);

  buscar(): void {
    this.error.set(null);
    this.ticket.set(null);
    this.cargando.set(true);

    this.ticketService.seguimiento(this.codigo.trim()).subscribe({
      next: (ticket) => {
        this.cargando.set(false);
        this.ticket.set(ticket);
      },
      error: () => {
        this.cargando.set(false);
        this.error.set('No encontramos ningún ticket con ese código.');
      },
    });
  }
}

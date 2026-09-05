import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { TicketService } from '../../../core/services/ticket';
import { CategoriaService, Categoria } from '../../../core/services/categoria';

@Component({
  imports: [FormsModule, RouterLink],
  selector: 'app-crear-ticket',
  styleUrl: './crear-ticket.scss',
  templateUrl: './crear-ticket.html',
})
export class CrearTicket implements OnInit {
  private ticketService = inject(TicketService);
  private categoriaService = inject(CategoriaService);

  categorias = signal<Categoria[]>([]);
  cargando = signal(false);
  error = signal<string | null>(null);
  codigoGenerado = signal<string | null>(null);

  nombreSolicitante = '';
  emailSolicitante = '';
  telefonoSolicitante = '';
  titulo = '';
  descripcion = '';
  categoriaId: number | null = null;

  ngOnInit(): void {
    this.categoriaService.listar().subscribe({
      next: (categorias) => this.categorias.set(categorias),
      error: () => this.categorias.set([]),
    });
  }

  enviar(): void {
    this.error.set(null);
    this.cargando.set(true);

    this.ticketService
      .crear({
        nombreSolicitante: this.nombreSolicitante,
        emailSolicitante: this.emailSolicitante,
        telefonoSolicitante: this.telefonoSolicitante || undefined,
        titulo: this.titulo,
        descripcion: this.descripcion,
        categoriaId: this.categoriaId,
      })
      .subscribe({
        next: (ticket) => {
          this.cargando.set(false);
          this.codigoGenerado.set(ticket.codigoSeguimiento);
        },
        error: () => {
          this.cargando.set(false);
          this.error.set('No se pudo registrar el ticket. Verifica los datos e intenta de nuevo.');
        },
      });
  }

  nuevoTicket(): void {
    this.codigoGenerado.set(null);
    this.nombreSolicitante = '';
    this.emailSolicitante = '';
    this.telefonoSolicitante = '';
    this.titulo = '';
    this.descripcion = '';
    this.categoriaId = null;
  }
}

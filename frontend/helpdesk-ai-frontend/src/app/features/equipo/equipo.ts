import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { CrearUsuarioRequest, Usuario, UsuarioService } from '../../core/services/usuario';

@Component({
  imports: [CommonModule, FormsModule],
  selector: 'app-equipo',
  styleUrl: './equipo.scss',
  templateUrl: './equipo.html',
})
export class Equipo implements OnInit {
  private usuarioService = inject(UsuarioService);

  usuarios = signal<Usuario[]>([]);
  cargando = signal(true);
  error = signal<string | null>(null);
  mensajeExito = signal<string | null>(null);
  mostrarFormulario = signal(false);
  creando = signal(false);

  totalTecnicos = computed(() => this.usuarios().filter((u) => u.rol === 'TECNICO').length);
  totalActivos = computed(() => this.usuarios().filter((u) => u.activo).length);
  totalInactivos = computed(() => this.usuarios().filter((u) => !u.activo).length);
  cargaTotal = computed(() => this.usuarios().reduce((suma, u) => suma + u.ticketsActivos, 0));

  nombre = '';
  email = '';
  password = '';
  rol: 'ADMIN' | 'TECNICO' = 'TECNICO';

  ngOnInit(): void {
    this.cargar();
  }

  private cargar(): void {
    this.cargando.set(true);
    this.usuarioService.listarTodos().subscribe({
      next: (lista) => {
        this.usuarios.set(lista);
        this.cargando.set(false);
      },
      error: () => {
        this.error.set('No se pudo cargar el equipo.');
        this.cargando.set(false);
      },
    });
  }

  toggleFormulario(): void {
    this.mostrarFormulario.update((v) => !v);
    this.error.set(null);
  }

  crear(): void {
    if (!this.nombre.trim() || !this.email.trim() || this.password.length < 8) return;

    this.creando.set(true);
    this.error.set(null);

    const request: CrearUsuarioRequest = {
      nombre: this.nombre,
      email: this.email,
      password: this.password,
      rol: this.rol,
    };

    this.usuarioService.crear(request).subscribe({
      next: (creado) => {
        this.usuarios.update((lista) => [...lista, creado]);
        this.mensajeExito.set(`Usuario ${creado.nombre} creado correctamente.`);
        this.creando.set(false);
        this.mostrarFormulario.set(false);
        this.nombre = '';
        this.email = '';
        this.password = '';
        this.rol = 'TECNICO';
      },
      error: (err) => {
        this.creando.set(false);
        this.error.set(err?.error?.mensaje || 'No se pudo crear el usuario.');
      },
    });
  }

  cambiarEstado(usuario: Usuario, activo: boolean): void {
    this.usuarioService.cambiarEstado(usuario.id, activo).subscribe({
      next: (actualizado) => {
        this.usuarios.update((lista) => lista.map((u) => (u.id === actualizado.id ? actualizado : u)));
        this.mensajeExito.set(
          activo ? `${actualizado.nombre} fue reactivado.` : `${actualizado.nombre} fue desactivado.`
        );
      },
      error: () => this.error.set('No se pudo actualizar el estado del usuario.'),
    });
  }
}

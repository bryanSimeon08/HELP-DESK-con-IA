import { httpResource } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Categoria } from '../../../core/models/usuario.model';
import { CategoriaService } from '../../../core/services/administracion.service';
import { TicketService } from '../../../core/services/ticket.service';
import { aplicarErroresDelServidor } from '../../../core/utils/errores-formulario';
import { celularPeruValidator, noSoloEspaciosValidator } from '../../../core/validators/validadores';
import { Alerta } from '../../../shared/alerta/alerta';
import { CampoError } from '../../../shared/campo-error/campo-error';

const MAX_DESCRIPCION = 5000;

/** Formulario público para reportar una incidencia (sin cuenta). */
@Component({
  selector: 'app-crear-ticket',
  imports: [ReactiveFormsModule, RouterLink, CampoError, Alerta],
  templateUrl: './crear-ticket.html',
  styleUrl: './crear-ticket.scss',
})
export class CrearTicket {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly tickets = inject(TicketService);
  private readonly urlCategorias = inject(CategoriaService).url;

  // Las categorías se leen con httpResource: la lista es opcional, si falla el campo queda vacío.
  private readonly categoriasApi = httpResource<Categoria[]>(() => this.urlCategorias);
  // value() lanza un error si la petición falló: por eso se lee solo cuando hasValue().
  protected readonly categorias = computed(() => (this.categoriasApi.hasValue() ? this.categoriasApi.value() : []));

  // Mismas reglas que @Valid en CrearTicketRequest (Spring Boot). El backend vuelve a validar.
  protected readonly form = this.fb.group({
    nombreSolicitante: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(120), noSoloEspaciosValidator]],
    emailSolicitante: ['', [Validators.required, Validators.email, Validators.maxLength(150)]],
    telefonoSolicitante: ['', [celularPeruValidator]],
    categoriaId: this.fb.control<number | null>(null),
    titulo: ['', [Validators.required, Validators.minLength(5), Validators.maxLength(150), noSoloEspaciosValidator]],
    descripcion: ['', [Validators.required, Validators.minLength(10), Validators.maxLength(MAX_DESCRIPCION), noSoloEspaciosValidator]],
    // Ley 29733: consentimiento informado (el backend lo exige con @AssertTrue).
    aceptaPrivacidad: [false, [Validators.requiredTrue]],
  });

  protected readonly maxDescripcion = MAX_DESCRIPCION;
  private readonly descripcion = toSignal(this.form.controls.descripcion.valueChanges, { initialValue: '' });
  protected readonly caracteres = computed(() => this.descripcion().length);

  protected readonly enviando = signal(false);
  protected readonly error = signal('');
  protected readonly codigoGenerado = signal<string | null>(null);

  enviar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched(); // muestra todos los errores de una vez
      return;
    }
    const datos = this.form.getRawValue();
    this.enviando.set(true);
    this.error.set('');

    this.tickets
      .crear({
        nombreSolicitante: datos.nombreSolicitante.trim(),
        emailSolicitante: datos.emailSolicitante.trim(),
        telefonoSolicitante: datos.telefonoSolicitante.trim() || undefined,
        titulo: datos.titulo.trim(),
        descripcion: datos.descripcion.trim(),
        categoriaId: datos.categoriaId,
        aceptaPrivacidad: datos.aceptaPrivacidad,
      })
      .subscribe({
        next: (ticket) => {
          this.enviando.set(false);
          this.codigoGenerado.set(ticket.codigoSeguimiento);
        },
        error: (err: unknown) => {
          this.enviando.set(false);
          // Los errores por campo del backend (400) aparecen debajo de cada campo.
          this.error.set(aplicarErroresDelServidor(this.form, err));
        },
      });
  }

  nuevoTicket(): void {
    this.form.reset();
    this.codigoGenerado.set(null);
  }
}

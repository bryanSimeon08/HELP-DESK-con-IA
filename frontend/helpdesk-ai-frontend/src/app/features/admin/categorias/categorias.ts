import { httpResource } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, ValidatorFn, Validators } from '@angular/forms';
import { Categoria } from '../../../core/models/usuario.model';
import { CategoriaService } from '../../../core/services/administracion.service';
import { aplicarErroresDelServidor } from '../../../core/utils/errores-formulario';
import { mensajeError } from '../../../core/utils/mensaje-error';
import { noSoloEspaciosValidator } from '../../../core/validators/validadores';
import { Alerta } from '../../../shared/alerta/alerta';
import { CampoError } from '../../../shared/campo-error/campo-error';
import { Panel } from '../../../shared/panel/panel';

// Mismas reglas que CategoriaRequest (@NotBlank, @Size(min = 2, max = 80)).
const REGLAS_NOMBRE: ValidatorFn[] = [
  Validators.required,
  Validators.minLength(2),
  Validators.maxLength(80),
  noSoloEspaciosValidator,
];

/** CRUD de categorías (solo ADMIN). Un nombre repetido vuelve como 409 y se marca en el campo. */
@Component({
  selector: 'app-categorias',
  imports: [ReactiveFormsModule, Alerta, CampoError, Panel],
  templateUrl: './categorias.html',
})
export class Categorias {
  private readonly categoriasApi = inject(CategoriaService);
  private readonly fb = inject(NonNullableFormBuilder);

  protected readonly categorias = httpResource<Categoria[]>(() => this.categoriasApi.url);
  protected readonly lista = computed(() => (this.categorias.hasValue() ? this.categorias.value() : []));
  protected readonly errorLista = computed(() =>
    this.categorias.error() ? mensajeError(this.categorias.error(), 'No se pudieron cargar las categorías.') : '',
  );

  protected readonly formNueva = this.fb.group({ nombre: ['', REGLAS_NOMBRE] });
  protected readonly formEdicion = this.fb.group({ nombre: ['', REGLAS_NOMBRE] });
  protected readonly editandoId = signal<number | null>(null);

  protected readonly guardando = signal(false);
  protected readonly exito = signal('');
  protected readonly error = signal('');

  crear(): void {
    if (this.formNueva.invalid) {
      this.formNueva.markAllAsTouched();
      return;
    }
    this.avisar('', '');
    this.guardando.set(true);
    this.categoriasApi.crear(this.formNueva.getRawValue().nombre.trim()).subscribe({
      next: (creada) => {
        this.guardando.set(false);
        this.formNueva.reset();
        this.avisar(`Categoría "${creada.nombre}" creada.`);
        this.categorias.reload();
      },
      error: (err: unknown) => {
        this.guardando.set(false);
        this.error.set(aplicarErroresDelServidor(this.formNueva, err));
      },
    });
  }

  editar(categoria: Categoria): void {
    this.editandoId.set(categoria.id);
    this.formEdicion.reset({ nombre: categoria.nombre });
  }

  cancelarEdicion(): void {
    this.editandoId.set(null);
  }

  guardarEdicion(id: number): void {
    if (this.formEdicion.invalid) {
      this.formEdicion.markAllAsTouched();
      return;
    }
    this.avisar('', '');
    this.categoriasApi.actualizar(id, this.formEdicion.getRawValue().nombre.trim()).subscribe({
      next: (actualizada) => {
        this.editandoId.set(null);
        this.avisar(`Categoría renombrada a "${actualizada.nombre}".`);
        this.categorias.reload();
      },
      error: (err: unknown) => this.error.set(aplicarErroresDelServidor(this.formEdicion, err)),
    });
  }

  eliminar(categoria: Categoria): void {
    if (!confirm(`¿Eliminar la categoría "${categoria.nombre}"? Esta acción no se puede deshacer.`)) return;
    this.avisar('', '');
    this.categoriasApi.eliminar(categoria.id).subscribe({
      next: () => {
        this.avisar(`Categoría "${categoria.nombre}" eliminada.`);
        this.categorias.reload();
      },
      error: (err: unknown) => this.error.set(mensajeError(err, 'No se pudo eliminar la categoría.')),
    });
  }

  private avisar(exito: string, error = ''): void {
    this.exito.set(exito);
    this.error.set(error);
  }
}

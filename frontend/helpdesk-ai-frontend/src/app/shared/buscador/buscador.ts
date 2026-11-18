import { Component, input, output } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { debounceTime, distinctUntilChanged } from 'rxjs';

/**
 * Caja de búsqueda. Avisa al padre con output() cuando el usuario deja de escribir
 * (debounce de 350 ms) y expone limpiar(), que el padre llama con viewChild().
 */
@Component({
  selector: 'app-buscador',
  imports: [ReactiveFormsModule],
  template: `
    <div class="input-group input-group-sm">
      <span class="input-group-text bg-white"><i class="bi bi-search"></i></span>
      <input class="form-control" type="search" [formControl]="texto" [placeholder]="placeholder()"
             maxlength="100" aria-label="Buscar" />
    </div>
  `,
})
export class Buscador {
  readonly placeholder = input('Buscar...');
  readonly buscar = output<string>();

  protected readonly texto = new FormControl('', { nonNullable: true, validators: Validators.maxLength(100) });

  constructor() {
    this.texto.valueChanges
      .pipe(debounceTime(350), distinctUntilChanged(), takeUntilDestroyed())
      .subscribe((valor) => this.buscar.emit(valor.trim()));
  }

  /** El padre lo usa para borrar la búsqueda (botón "Limpiar filtros"). */
  limpiar(): void {
    this.texto.setValue('');
  }
}

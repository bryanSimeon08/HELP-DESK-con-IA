import { Pipe, PipeTransform } from '@angular/core';

const FORMATOS: Record<'larga' | 'corta', Intl.DateTimeFormatOptions> = {
  larga: { dateStyle: 'medium', timeStyle: 'short' },
  corta: { dateStyle: 'short', timeStyle: 'short' },
};

/** Fecha en formato peruano: {{ ticket.fechaCreacion | fecha }} o {{ x | fecha: 'corta' }} */
@Pipe({ name: 'fecha' })
export class FechaPipe implements PipeTransform {
  transform(iso: string | null | undefined, formato: 'larga' | 'corta' = 'larga'): string {
    return iso ? new Date(iso).toLocaleString('es-PE', FORMATOS[formato]) : '';
  }
}

// Formatos de fecha 'medium' (fecha + hora con segundos) y 'short'.
const FORMATOS: Record<'medium' | 'short', Intl.DateTimeFormatOptions> = {
  medium: { dateStyle: 'medium', timeStyle: 'medium' },
  short: { dateStyle: 'short', timeStyle: 'short' },
};

export function formatearFecha(iso: string | null | undefined, formato: 'medium' | 'short' = 'medium'): string {
  if (!iso) return '';
  return new Date(iso).toLocaleString('es-PE', FORMATOS[formato]);
}

import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { environment } from '../../../../environments/environment';
import { RestablecerClave } from './restablecer-clave';

describe('RestablecerClave', () => {
  const url = `${environment.apiUrl}/auth/restablecer-clave`;

  function crear(token?: string) {
    TestBed.configureTestingModule({
      imports: [RestablecerClave],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    const fixture = TestBed.createComponent(RestablecerClave);
    if (token) fixture.componentRef.setInput('token', token);
    fixture.detectChanges();
    return { fixture, backend: TestBed.inject(HttpTestingController), el: fixture.nativeElement as HTMLElement };
  }

  function escribir(el: HTMLElement, id: string, valor: string): void {
    const input = el.querySelector<HTMLInputElement>(`#${id}`)!;
    input.value = valor;
    input.dispatchEvent(new Event('input'));
    input.dispatchEvent(new Event('blur'));
  }

  it('sin token en la URL ofrece pedir un enlace nuevo', () => {
    const { el } = crear();
    expect(el.textContent).toContain('Falta el código del enlace');
    expect(el.querySelector('form')).toBeNull();
  });

  it('no envía nada si las contraseñas no coinciden', () => {
    const { fixture, backend, el } = crear('abc123');
    escribir(el, 'claveNueva', 'Nueva12345');
    escribir(el, 'confirmarClave', 'Otra12345');
    el.querySelector('form')!.dispatchEvent(new Event('submit'));
    fixture.detectChanges();

    backend.expectNone(url);
    expect(el.textContent).toContain('Las contraseñas no coinciden');
  });

  it('con un enlace vencido muestra el mensaje del servidor', () => {
    const { fixture, backend, el } = crear('vencido');
    escribir(el, 'claveNueva', 'Nueva12345');
    escribir(el, 'confirmarClave', 'Nueva12345');
    el.querySelector('form')!.dispatchEvent(new Event('submit'));

    backend.expectOne(url).flush(
      { status: 400, mensaje: 'Hay campos con datos inválidos', errores: { token: 'El enlace ya venció.' } },
      { status: 400, statusText: 'Bad Request' },
    );
    fixture.detectChanges();
    expect(el.textContent).toContain('El enlace ya venció.');
  });

  it('al guardar lleva al login con el aviso de contraseña actualizada', () => {
    const { backend, el } = crear('abc123');
    const navegar = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    escribir(el, 'claveNueva', 'Nueva12345');
    escribir(el, 'confirmarClave', 'Nueva12345');
    el.querySelector('form')!.dispatchEvent(new Event('submit'));

    backend.expectOne(url).flush(null, { status: 204, statusText: 'No Content' });
    expect(navegar).toHaveBeenCalledWith(['/login'], { queryParams: { motivo: 'clave' } });
  });
});

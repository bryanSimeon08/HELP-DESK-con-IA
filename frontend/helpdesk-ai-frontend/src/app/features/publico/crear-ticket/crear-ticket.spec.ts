import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { environment } from '../../../../environments/environment';
import { CrearTicket } from './crear-ticket';

/** Ley 29733: sin aceptar la política de privacidad el ticket no sale del navegador. */
describe('CrearTicket · consentimiento', () => {
  const urlTickets = `${environment.apiUrl}/tickets`;

  function crear() {
    TestBed.configureTestingModule({
      imports: [CrearTicket],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    const fixture = TestBed.createComponent(CrearTicket);
    fixture.detectChanges();
    const backend = TestBed.inject(HttpTestingController);
    backend.match(`${environment.apiUrl}/categorias`).forEach((r) => r.flush([]));
    return { fixture, backend, el: fixture.nativeElement as HTMLElement };
  }

  function escribir(el: HTMLElement, id: string, valor: string): void {
    const campo = el.querySelector<HTMLInputElement | HTMLTextAreaElement>(`#${id}`)!;
    campo.value = valor;
    campo.dispatchEvent(new Event('input'));
  }

  function llenar(el: HTMLElement): void {
    escribir(el, 'nombre', 'Ana Torres');
    escribir(el, 'email', 'ana@correo.com');
    escribir(el, 'titulo', 'No hay internet');
    escribir(el, 'descripcion', 'Sin conexión en el aula 201 desde la mañana');
  }

  it('la casilla enlaza a la política de privacidad', () => {
    const { el } = crear();
    expect(el.querySelector('label[for="aceptaPrivacidad"] a')?.getAttribute('href')).toBe('/privacidad');
  });

  it('sin aceptar no envía el ticket y explica por qué', () => {
    const { fixture, backend, el } = crear();
    llenar(el);
    el.querySelector('form')!.dispatchEvent(new Event('submit'));
    fixture.detectChanges();

    backend.expectNone(urlTickets);
    expect(el.textContent).toContain('Debes aceptar la política de privacidad');
  });

  it('al aceptar envía aceptaPrivacidad: true', () => {
    const { backend, el } = crear();
    llenar(el);
    const casilla = el.querySelector<HTMLInputElement>('#aceptaPrivacidad')!;
    casilla.click();
    el.querySelector('form')!.dispatchEvent(new Event('submit'));

    const req = backend.expectOne(urlTickets);
    expect(req.request.body.aceptaPrivacidad).toBe(true);
    req.flush({ codigoSeguimiento: '35ee11bd-1262-4f2e-885f-4cafb9f9e323' });
  });
});

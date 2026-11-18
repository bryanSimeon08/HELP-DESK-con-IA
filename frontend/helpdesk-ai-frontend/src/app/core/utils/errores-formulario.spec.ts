import { HttpErrorResponse } from '@angular/common/http';
import { FormControl, FormGroup, Validators } from '@angular/forms';
import { aplicarErroresDelServidor, debeMostrarError, mensajeDeControl } from './errores-formulario';
import { mensajeError } from './mensaje-error';

const errorApi = (status: number, cuerpo: object) => new HttpErrorResponse({ status, error: cuerpo });

describe('errores del servidor en formularios', () => {
  it('pone cada error de "errores" en su campo y resume arriba', () => {
    const form = new FormGroup({ email: new FormControl('ana@correo.com'), nombre: new FormControl('Ana') });
    const err = errorApi(409, {
      mensaje: 'No se pudo guardar: el dato ya existe.',
      errores: { email: 'Ya existe un usuario registrado con ese correo.' },
    });

    const general = aplicarErroresDelServidor(form, err);

    expect(general).toBe('Revisa los campos marcados.');
    expect(form.controls.email.errors?.['servidor']).toBe('Ya existe un usuario registrado con ese correo.');
    expect(form.controls.email.touched).toBe(true);
    expect(mensajeDeControl(form.controls.email)).toBe('Ya existe un usuario registrado con ese correo.');
  });

  it('usa el alias cuando el nombre de la API y el del formulario son distintos', () => {
    const form = new FormGroup({ confirmarPassword: new FormControl('x') });
    const err = errorApi(400, { errores: { passwordsCoinciden: 'Las contraseñas no coinciden' } });

    aplicarErroresDelServidor(form, err, { passwordsCoinciden: 'confirmarPassword' });

    expect(form.controls.confirmarPassword.errors?.['servidor']).toBe('Las contraseñas no coinciden');
  });

  it('sin errores por campo devuelve el mensaje del backend', () => {
    const form = new FormGroup({ nombre: new FormControl('x') });
    const err = errorApi(422, { mensaje: 'Debe documentar la solución antes de resolver o cerrar el ticket' });

    expect(aplicarErroresDelServidor(form, err)).toBe('Debe documentar la solución antes de resolver o cerrar el ticket');
  });

  it('el error del servidor desaparece cuando el usuario corrige el campo', () => {
    const control = new FormControl('repetido', Validators.required);
    control.setErrors({ servidor: 'Ya existe' });
    control.setValue('nuevo');
    expect(control.errors).toBeNull();
  });

  it('solo muestra errores de campos inválidos que el usuario ya tocó', () => {
    const control = new FormControl('', Validators.required);
    expect(debeMostrarError(control)).toBe(false);
    control.markAsTouched();
    expect(debeMostrarError(control)).toBe(true);
    expect(mensajeDeControl(control)).toBe('Este campo es obligatorio.');
  });

  it('traduce los códigos HTTP a mensajes claros', () => {
    expect(mensajeError(errorApi(0, {}))).toContain('No hay conexión');
    expect(mensajeError(errorApi(429, {}))).toContain('demasiadas solicitudes');
    expect(mensajeError(errorApi(500, {}))).toContain('Error interno');
  });
});

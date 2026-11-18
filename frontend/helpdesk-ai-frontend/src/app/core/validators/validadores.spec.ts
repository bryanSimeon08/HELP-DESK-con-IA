import { FormControl, FormGroup } from '@angular/forms';
import {
  camposIgualesValidator,
  celularPeruValidator,
  codigoSeguimientoValidator,
  noSoloEspaciosValidator,
  passwordFuerteValidator,
} from './validadores';

const control = (valor: string) => new FormControl(valor);

describe('validadores propios', () => {
  it('celularPeruValidator acepta 9 dígitos que empiezan con 9 y deja pasar el vacío', () => {
    expect(celularPeruValidator(control('987654321'))).toBeNull();
    expect(celularPeruValidator(control(''))).toBeNull();
    expect(celularPeruValidator(control('12345'))).toEqual({ celularInvalido: true });
    expect(celularPeruValidator(control('887654321'))).toEqual({ celularInvalido: true });
  });

  it('codigoSeguimientoValidator exige un UUID', () => {
    expect(codigoSeguimientoValidator(control('913fd333-2c3b-47f3-b981-2692e116bbe4'))).toBeNull();
    expect(codigoSeguimientoValidator(control('abc-123'))).toEqual({ codigoInvalido: true });
  });

  it('noSoloEspaciosValidator rechaza textos que solo tienen espacios', () => {
    expect(noSoloEspaciosValidator(control('   '))).toEqual({ soloEspacios: true });
    expect(noSoloEspaciosValidator(control(' hola '))).toBeNull();
  });

  it('passwordFuerteValidator pide al menos una letra y un número', () => {
    expect(passwordFuerteValidator(control('soloLetras'))).toEqual({ passwordDebil: true });
    expect(passwordFuerteValidator(control('12345678'))).toEqual({ passwordDebil: true });
    expect(passwordFuerteValidator(control('Clave2026'))).toBeNull();
  });

  it('camposIgualesValidator marca el GRUPO cuando la confirmación no coincide', () => {
    const form = new FormGroup(
      { password: new FormControl('Clave2026'), confirmar: new FormControl('Otra2026') },
      { validators: camposIgualesValidator('password', 'confirmar') },
    );
    expect(form.hasError('camposDistintos')).toBe(true);

    form.controls.confirmar.setValue('Clave2026');
    expect(form.hasError('camposDistintos')).toBe(false);
  });
});

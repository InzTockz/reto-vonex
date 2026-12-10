import { FormArray, FormControl } from '@angular/forms';
import { PATRONES, sinRepetidos, TAMANIO_MAXIMO_FOTO_BYTES, validarFoto } from './validaciones';

describe('Validaciones de contacto', () => {
  it('el celular debe tener 9 dígitos y empezar con 9', () => {
    expect(PATRONES.celularPeru.test('987654321')).toBeTrue();
    expect(PATRONES.celularPeru.test('887654321')).toBeFalse();
    expect(PATRONES.celularPeru.test('98765432')).toBeFalse();
  });

  it('el nombre acepta tildes y ñ, pero no números', () => {
    expect(PATRONES.nombre.test('José Ñahui')).toBeTrue();
    expect(PATRONES.nombre.test('Ana1')).toBeFalse();
  });

  it('el DNI conserva el cero inicial y exige 8 dígitos', () => {
    expect(PATRONES.dni.test('01234567')).toBeTrue();
    expect(PATRONES.dni.test('1234567')).toBeFalse();
  });

  it('detecta correos repetidos sin importar mayúsculas', () => {
    const correos = new FormArray([new FormControl('Ana@correo.pe'), new FormControl('ana@correo.pe')]);
    expect(sinRepetidos(true)(correos)).toEqual({ repetido: 'ana@correo.pe' });
  });

  it('no marca repetidos cuando todos son distintos', () => {
    const telefonos = new FormArray([new FormControl('911111111'), new FormControl('922222222')]);
    expect(sinRepetidos()(telefonos)).toBeNull();
  });

  it('rechaza fotos de otro tipo o de más de 2 MB', () => {
    expect(validarFoto(new File(['x'], 'doc.pdf', { type: 'application/pdf' }))).toContain('solo JPG, PNG o WebP');
    const grande = new File([new Uint8Array(TAMANIO_MAXIMO_FOTO_BYTES + 1)], 'grande.png', { type: 'image/png' });
    expect(validarFoto(grande)).toContain('2 MB');
    expect(validarFoto(new File(['x'], 'foto.png', { type: 'image/png' }))).toBeNull();
  });
});

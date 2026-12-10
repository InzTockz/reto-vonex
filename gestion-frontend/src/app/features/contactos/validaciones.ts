import { AbstractControl, FormArray, ValidationErrors, ValidatorFn } from '@angular/forms';

/**
 * Las mismas reglas que valida el backend (PatronesValidacion.java). Aquí solo sirven para avisar antes
 * de enviar: la validación que cuenta es la del servidor.
 */
export const PATRONES = {
  nombre: /^[\p{L} ]+$/u,
  dni: /^\d{8}$/,
  celularPeru: /^9\d{8}$/,
  correo: /^[^@\s]+@[^@\s]+\.[^@\s]+$/,
};

export const MAXIMO_TELEFONOS = 5;
export const MAXIMO_CORREOS = 5;
export const TIPOS_FOTO_PERMITIDOS = ['image/jpeg', 'image/png', 'image/webp'];
export const TAMANIO_MAXIMO_FOTO_BYTES = 2 * 1024 * 1024;

/**
 * Error { repetido: valor } si dos elementos del FormArray son iguales.
 * ignorarMayusculas: para correos, donde "Ana@x.pe" y "ana@x.pe" son el mismo (el backend los pasa a minúsculas).
 */
export function sinRepetidos(ignorarMayusculas = false): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    if (!(control instanceof FormArray)) {
      return null;
    }
    const vistos = new Set<string>();
    for (const valor of control.value as string[]) {
      const normalizado = ignorarMayusculas ? valor.trim().toLowerCase() : valor.trim();
      if (!normalizado) {
        continue;
      }
      if (vistos.has(normalizado)) {
        return { repetido: normalizado };
      }
      vistos.add(normalizado);
    }
    return null;
  };
}

/** Devuelve el mensaje de error de la foto o null si es válida. */
export function validarFoto(archivo: File): string | null {
  if (!TIPOS_FOTO_PERMITIDOS.includes(archivo.type)) {
    return 'Formato no permitido: solo JPG, PNG o WebP';
  }
  if (archivo.size > TAMANIO_MAXIMO_FOTO_BYTES) {
    return 'La foto no debe superar los 2 MB';
  }
  return null;
}

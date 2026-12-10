import { HttpErrorResponse } from '@angular/common/http';
import { ErrorResponse } from '../modelos/error-response';

export interface ErrorApi {
  mensaje: string;
  errores: Record<string, string>;
}

/** Convierte cualquier error HTTP en un mensaje para mostrar, sin exponer detalles técnicos. */
export function leerErrorApi(error: unknown): ErrorApi {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) {
      return { mensaje: 'No se pudo conectar con el servidor', errores: {} };
    }
    const cuerpo = error.error as Partial<ErrorResponse> | null;
    if (cuerpo && typeof cuerpo.mensaje === 'string') {
      return { mensaje: cuerpo.mensaje, errores: cuerpo.errores ?? {} };
    }
  }
  return { mensaje: 'Ocurrió un error inesperado', errores: {} };
}

/** Formato único de error del backend (ErrorResponse en Java). */
export interface ErrorResponse {
  estado: number;
  mensaje: string;
  /** campo → mensaje, solo cuando hay datos inválidos. Ej.: { "dni": "El DNI debe tener exactamente 8 dígitos" } */
  errores: Record<string, string>;
}

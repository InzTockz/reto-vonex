export type TipoContacto = 'CLIENTE' | 'PROVEEDOR';

/** Respuesta del backend (ContactoResponse en Java). */
export interface Contacto {
  idContacto: number;
  nombres: string;
  apellidos: string;
  dni: string;
  tipo: TipoContacto;
  telefonos: string[];
  correos: string[];
  fotoUrl: string | null;
  creadoEn: string;
  actualizadoEn: string;
}

/** Datos que se envían al crear o editar (ContactoRequest en Java). La foto viaja aparte. */
export interface ContactoRequest {
  nombres: string;
  apellidos: string;
  dni: string;
  tipo: TipoContacto;
  telefonos: string[];
  correos: string[];
}

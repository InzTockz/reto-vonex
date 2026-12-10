import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { PaginaResponse } from '../../core/modelos/pagina-response';
import { Contacto, ContactoRequest } from './contacto.model';

const URL_CONTACTOS = '/api/contactos';

@Injectable({ providedIn: 'root' })
export class ContactoService {
  private readonly http = inject(HttpClient);

  listar(textoBusqueda: string, numeroPagina: number, tamanioPagina: number): Observable<PaginaResponse<Contacto>> {
    let parametros = new HttpParams().set('page', numeroPagina).set('size', tamanioPagina);
    const texto = textoBusqueda.trim();
    if (texto) {
      parametros = parametros.set('busqueda', texto);
    }
    return this.http.get<PaginaResponse<Contacto>>(URL_CONTACTOS, { params: parametros });
  }

  obtener(idContacto: number): Observable<Contacto> {
    return this.http.get<Contacto>(`${URL_CONTACTOS}/${idContacto}`);
  }

  crear(datos: ContactoRequest, foto: File): Observable<Contacto> {
    return this.http.post<Contacto>(URL_CONTACTOS, this.armarFormulario(datos, foto));
  }

  /** Si foto es null, el backend conserva la foto actual. */
  actualizar(idContacto: number, datos: ContactoRequest, foto: File | null): Observable<Contacto> {
    return this.http.put<Contacto>(`${URL_CONTACTOS}/${idContacto}`, this.armarFormulario(datos, foto));
  }

  eliminar(idContacto: number): Observable<void> {
    return this.http.delete<void>(`${URL_CONTACTOS}/${idContacto}`);
  }

  /**
   * multipart/form-data con dos partes: "datos" y "foto".
   * "datos" va como Blob de tipo application/json: Spring solo lo convierte en ContactoRequest
   * si la parte declara ese Content-Type (un texto simple llegaría como text/plain y daría 415).
   */
  private armarFormulario(datos: ContactoRequest, foto: File | null): FormData {
    const formulario = new FormData();
    formulario.append('datos', new Blob([JSON.stringify(datos)], { type: 'application/json' }));
    if (foto) {
      formulario.append('foto', foto);
    }
    return formulario;
  }
}

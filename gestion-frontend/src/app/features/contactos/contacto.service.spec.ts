import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ContactoRequest } from './contacto.model';
import { ContactoService } from './contacto.service';

describe('ContactoService', () => {
  const datos: ContactoRequest = {
    nombres: 'Ana',
    apellidos: 'Pérez',
    dni: '01234567',
    tipo: 'CLIENTE',
    telefonos: ['987654321'],
    correos: ['ana@correo.pe'],
  };
  let contactoService: ContactoService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideZonelessChangeDetection(), provideHttpClient(), provideHttpClientTesting()],
    });
    contactoService = TestBed.inject(ContactoService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('lista con página y tamaño, y omite la búsqueda vacía', () => {
    contactoService.listar('   ', 2, 10).subscribe();

    const peticion = http.expectOne((req) => req.url === '/api/contactos');
    expect(peticion.request.params.get('page')).toBe('2');
    expect(peticion.request.params.get('size')).toBe('10');
    expect(peticion.request.params.has('busqueda')).toBeFalse();
    peticion.flush({ contenido: [], pagina: 2, tamanio: 10, totalElementos: 0, totalPaginas: 0 });
  });

  it('envía la búsqueda sin espacios sobrantes', () => {
    contactoService.listar('  pérez ', 0, 10).subscribe();
    const peticion = http.expectOne((req) => req.url === '/api/contactos');
    expect(peticion.request.params.get('busqueda')).toBe('pérez');
    peticion.flush({ contenido: [], pagina: 0, tamanio: 10, totalElementos: 0, totalPaginas: 0 });
  });

  it('crea con multipart: "datos" como JSON y "foto" como archivo', async () => {
    const foto = new File([new Uint8Array([0x89, 0x50])], 'foto.png', { type: 'image/png' });
    contactoService.crear(datos, foto).subscribe();

    const peticion = http.expectOne('/api/contactos');
    expect(peticion.request.method).toBe('POST');
    const formulario = peticion.request.body as FormData;
    const parteDatos = formulario.get('datos') as Blob;
    expect(parteDatos.type).toBe('application/json');
    expect(JSON.parse(await parteDatos.text())).toEqual(datos);
    expect(formulario.get('foto')).toBe(foto);
    peticion.flush({});
  });

  it('al editar sin foto nueva no envía la parte "foto"', () => {
    contactoService.actualizar(7, datos, null).subscribe();

    const peticion = http.expectOne('/api/contactos/7');
    expect(peticion.request.method).toBe('PUT');
    expect((peticion.request.body as FormData).has('foto')).toBeFalse();
    peticion.flush({});
  });
});

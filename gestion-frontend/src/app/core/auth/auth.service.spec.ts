import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { AuthService } from './auth.service';

describe('AuthService', () => {
  let authService: AuthService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideZonelessChangeDetection(), provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    authService = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('con sesión activa guarda el usuario y responde true', () => {
    let haySesion: boolean | undefined;
    authService.verificarSesion().subscribe((resultado) => (haySesion = resultado));

    http.expectOne('/api/auth/me').flush({ username: 'admin', rol: 'ADMINISTRADOR' });

    expect(haySesion).toBeTrue();
    expect(authService.usuario()?.username).toBe('admin');
    expect(authService.esAdministrador()).toBeTrue();
  });

  it('sin sesión (401) responde false y no vuelve a preguntar al servidor', () => {
    let haySesion: boolean | undefined;
    authService.verificarSesion().subscribe((resultado) => (haySesion = resultado));
    http.expectOne('/api/auth/me').flush({ estado: 401 }, { status: 401, statusText: 'Unauthorized' });

    expect(haySesion).toBeFalse();
    expect(authService.usuario()).toBeNull();

    authService.verificarSesion().subscribe();
    http.expectNone('/api/auth/me');
  });

  it('el login envía usuario y contraseña como formulario, no como JSON', () => {
    authService.login('admin', 'Clave123').subscribe();

    const peticion = http.expectOne('/api/auth/login');
    expect(peticion.request.method).toBe('POST');
    expect(peticion.request.serializeBody()).toBe('username=admin&password=Clave123');
    expect(peticion.request.detectContentTypeHeader()).toContain('application/x-www-form-urlencoded');
    peticion.flush({ username: 'admin', rol: 'USUARIO' });

    expect(authService.usuario()?.rol).toBe('USUARIO');
    expect(authService.esAdministrador()).toBeFalse();
  });

  it('el logout olvida la sesión y vuelve al login', () => {
    const router = TestBed.inject(Router);
    spyOn(router, 'navigateByUrl').and.resolveTo(true);
    authService.login('admin', 'Clave123').subscribe();
    http.expectOne('/api/auth/login').flush({ username: 'admin', rol: 'ADMINISTRADOR' });

    authService.logout().subscribe();
    http.expectOne('/api/auth/logout').flush(null, { status: 204, statusText: 'No Content' });

    expect(authService.usuario()).toBeUndefined();
    expect(router.navigateByUrl).toHaveBeenCalledWith('/login');
  });
});

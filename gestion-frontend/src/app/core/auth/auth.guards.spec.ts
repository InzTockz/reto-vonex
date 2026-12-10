import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, provideRouter, Router, RouterStateSnapshot, UrlTree } from '@angular/router';
import { firstValueFrom, Observable, of } from 'rxjs';
import { autenticadoGuard, invitadoGuard } from './auth.guards';
import { AuthService } from './auth.service';

describe('Guards de autenticación', () => {
  function configurar(haySesion: boolean): void {
    TestBed.configureTestingModule({
      providers: [
        provideZonelessChangeDetection(),
        provideRouter([]),
        { provide: AuthService, useValue: { verificarSesion: () => of(haySesion) } },
      ],
    });
  }

  function ejecutar(guard: typeof autenticadoGuard): Promise<boolean | UrlTree> {
    const resultado = TestBed.runInInjectionContext(() =>
      guard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot),
    ) as Observable<boolean | UrlTree>;
    return firstValueFrom(resultado);
  }

  it('sin sesión, las pantallas protegidas redirigen al login', async () => {
    configurar(false);
    const resultado = await ejecutar(autenticadoGuard);
    expect(TestBed.inject(Router).serializeUrl(resultado as UrlTree)).toBe('/login');
  });

  it('con sesión, deja entrar a las pantallas protegidas', async () => {
    configurar(true);
    expect(await ejecutar(autenticadoGuard)).toBeTrue();
  });

  it('con sesión, el login redirige a la lista de contactos', async () => {
    configurar(true);
    const resultado = await ejecutar(invitadoGuard);
    expect(TestBed.inject(Router).serializeUrl(resultado as UrlTree)).toBe('/contactos');
  });
});

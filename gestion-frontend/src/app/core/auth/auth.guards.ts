import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { map } from 'rxjs';
import { AuthService } from './auth.service';

/**
 * Solo deja entrar con sesión; si no, manda al login.
 * Es una ayuda de navegación, no seguridad: la protección real está en el backend (SecurityConfig).
 */
export const autenticadoGuard: CanActivateFn = () => {
  const router = inject(Router);
  return inject(AuthService)
    .verificarSesion()
    .pipe(map((haySesion) => (haySesion ? true : router.createUrlTree(['/login']))));
};

/** Quien ya tiene sesión no necesita ver el login. */
export const invitadoGuard: CanActivateFn = () => {
  const router = inject(Router);
  return inject(AuthService)
    .verificarSesion()
    .pipe(map((haySesion) => (haySesion ? router.createUrlTree(['/contactos']) : true)));
};

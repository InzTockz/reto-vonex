import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from '../auth/auth.service';

/**
 * Si el backend responde 401 en medio del uso (sesión cerrada en otra pestaña o tokens revocados),
 * se olvida la sesión local y se vuelve al login. Las rutas /api/auth/* manejan su propio 401.
 */
export const sesionExpiradaInterceptor: HttpInterceptorFn = (peticion, siguiente) => {
  const authService = inject(AuthService);
  const router = inject(Router);

  return siguiente(peticion).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse && error.status === 401 && !peticion.url.startsWith('/api/auth/')) {
        authService.olvidarSesion();
        void router.navigateByUrl('/login');
      }
      return throwError(() => error);
    }),
  );
};

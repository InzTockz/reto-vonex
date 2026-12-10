import { provideHttpClient, withInterceptors, withXsrfConfiguration } from '@angular/common/http';
import { ApplicationConfig, provideBrowserGlobalErrorListeners, provideZonelessChangeDetection } from '@angular/core';
import { provideRouter, withComponentInputBinding } from '@angular/router';

import { routes } from './app.routes';
import { sesionExpiradaInterceptor } from './core/http/sesion-expirada.interceptor';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideZonelessChangeDetection(),
    // withComponentInputBinding: los parámetros de la ruta (:id) llegan como input() del componente.
    provideRouter(routes, withComponentInputBinding()),
    provideHttpClient(
      // Angular lee la cookie XSRF-TOKEN y la envía en la cabecera X-XSRF-TOKEN en POST, PUT y DELETE.
      // Son los nombres que usa Spring Security; se declaran explícitos para que se vea la conexión.
      withXsrfConfiguration({ cookieName: 'XSRF-TOKEN', headerName: 'X-XSRF-TOKEN' }),
      withInterceptors([sesionExpiradaInterceptor]),
    ),
  ],
};

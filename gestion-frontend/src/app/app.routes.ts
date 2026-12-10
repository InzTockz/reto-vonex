import { Routes } from '@angular/router';
import { autenticadoGuard, invitadoGuard } from './core/auth/auth.guards';

/** loadComponent: cada pantalla se descarga solo cuando se visita (carga inicial más liviana). */
export const routes: Routes = [
  {
    path: 'login',
    title: 'Iniciar sesión',
    canActivate: [invitadoGuard],
    loadComponent: () => import('./features/auth/login/login').then((m) => m.Login),
  },
  {
    path: 'contactos',
    canActivate: [autenticadoGuard],
    children: [
      {
        path: '',
        title: 'Contactos',
        loadComponent: () => import('./features/contactos/lista/contacto-lista').then((m) => m.ContactoLista),
      },
      {
        path: 'nuevo',
        title: 'Nuevo contacto',
        loadComponent: () =>
          import('./features/contactos/formulario/contacto-formulario').then((m) => m.ContactoFormulario),
      },
      {
        path: ':id',
        title: 'Detalle del contacto',
        loadComponent: () => import('./features/contactos/detalle/contacto-detalle').then((m) => m.ContactoDetalle),
      },
      {
        path: ':id/editar',
        title: 'Editar contacto',
        loadComponent: () =>
          import('./features/contactos/formulario/contacto-formulario').then((m) => m.ContactoFormulario),
      },
    ],
  },
  { path: '', pathMatch: 'full', redirectTo: 'contactos' },
  { path: '**', redirectTo: 'contactos' },
];

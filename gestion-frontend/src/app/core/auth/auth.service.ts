import { HttpClient, HttpParams } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, finalize, map, Observable, of, tap } from 'rxjs';
import { UsuarioSesion } from '../modelos/usuario-sesion';

/**
 * Estado de la sesión en el frontend.
 * La sesión real vive en cookies HttpOnly que JavaScript no puede leer (es su protección contra XSS):
 * por eso se pregunta al backend con GET /api/auth/me en lugar de guardar un token en localStorage.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  /** undefined = todavía no se preguntó al servidor; null = no hay sesión. */
  private readonly usuarioActual = signal<UsuarioSesion | null | undefined>(undefined);

  readonly usuario = this.usuarioActual.asReadonly();
  readonly esAdministrador = computed(() => this.usuarioActual()?.rol === 'ADMINISTRADOR');

  /** Indica si hay sesión. Solo consulta al servidor la primera vez (o después de olvidarSesion). */
  verificarSesion(): Observable<boolean> {
    const usuario = this.usuarioActual();
    if (usuario !== undefined) {
      return of(usuario !== null);
    }
    return this.http.get<UsuarioSesion>('/api/auth/me').pipe(
      tap((usuarioSesion) => this.usuarioActual.set(usuarioSesion)),
      map(() => true),
      catchError(() => {
        this.usuarioActual.set(null);
        return of(false);
      }),
    );
  }

  /** Spring Security espera username y password como formulario (application/x-www-form-urlencoded). */
  login(username: string, password: string): Observable<UsuarioSesion> {
    const cuerpo = new HttpParams().set('username', username).set('password', password);
    return this.http
      .post<UsuarioSesion>('/api/auth/login', cuerpo)
      .pipe(tap((usuarioSesion) => this.usuarioActual.set(usuarioSesion)));
  }

  logout(): Observable<void> {
    return this.http.post<void>('/api/auth/logout', null).pipe(
      finalize(() => {
        this.olvidarSesion();
        void this.router.navigateByUrl('/login');
      }),
    );
  }

  /**
   * Vuelve al estado "sin comprobar" (no a "sin sesión"): así la próxima navegación consulta /api/auth/me,
   * y esa respuesta trae una cookie XSRF-TOKEN nueva (el logout borra la anterior y sin ella el login fallaría).
   */
  olvidarSesion(): void {
    this.usuarioActual.set(undefined);
  }
}

export type Rol = 'ADMINISTRADOR' | 'USUARIO';

/** Respuesta de GET /api/auth/me y de POST /api/auth/login. */
export interface UsuarioSesion {
  username: string;
  rol: Rol;
}

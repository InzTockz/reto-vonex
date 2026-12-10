package com.gestion.security;

import com.gestion.dto.response.ErrorResponse;
import com.gestion.dto.response.UsuarioSesionResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

/**
 * Respuestas JSON de la capa de seguridad. Por defecto Spring Security redirige a una página de login HTML,
 * algo que no sirve a una API consumida por Angular.
 */
@Component
@RequiredArgsConstructor
public class ManejadorRespuestasSeguridad {

    // Mismo mensaje para usuario inexistente, contraseña incorrecta o usuario deshabilitado:
    // así no se revela qué usernames existen.
    private static final String MENSAJE_LOGIN_FALLIDO = "Usuario o contraseña incorrectos";
    private static final String PREFIJO_ROL = "ROLE_";

    private final JsonMapper jsonMapper;

    public void loginExitoso(HttpServletRequest request, HttpServletResponse response, Authentication autenticacion)
            throws IOException {
        // Al iniciar sesión Spring cambia el token CSRF; se carga aquí para que la respuesta ya traiga la cookie nueva.
        CsrfCookieFilter.cargarTokenCsrf(request);
        escribirJson(response, HttpStatus.OK, crearUsuarioSesion(autenticacion));
    }

    public void loginFallido(HttpServletRequest request, HttpServletResponse response, AuthenticationException error)
            throws IOException {
        escribirError(response, HttpStatus.UNAUTHORIZED, MENSAJE_LOGIN_FALLIDO);
    }

    public void noAutenticado(HttpServletRequest request, HttpServletResponse response, AuthenticationException error)
            throws IOException {
        escribirError(response, HttpStatus.UNAUTHORIZED, "Debe iniciar sesión");
    }

    public void accesoDenegado(HttpServletRequest request, HttpServletResponse response, AccessDeniedException error)
            throws IOException {
        escribirError(response, HttpStatus.FORBIDDEN, "No tiene permisos para realizar esta acción");
    }

    public static UsuarioSesionResponse crearUsuarioSesion(Authentication autenticacion) {
        String rol = autenticacion.getAuthorities().stream()
                .map(permiso -> permiso.getAuthority())
                .filter(permiso -> permiso.startsWith(PREFIJO_ROL))
                .map(permiso -> permiso.substring(PREFIJO_ROL.length()))
                .findFirst()
                .orElse(null);
        return new UsuarioSesionResponse(autenticacion.getName(), rol);
    }

    private void escribirError(HttpServletResponse response, HttpStatus estado, String mensaje) throws IOException {
        escribirJson(response, estado, new ErrorResponse(estado.value(), mensaje));
    }

    private void escribirJson(HttpServletResponse response, HttpStatus estado, Object cuerpo) throws IOException {
        response.setStatus(estado.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        jsonMapper.writeValue(response.getOutputStream(), cuerpo);
    }
}

package com.gestion.controller;

import com.gestion.dto.response.UsuarioSesionResponse;
import com.gestion.security.ManejadorRespuestasSeguridad;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * El login y el logout los atienden los filtros de Spring Security (ver SecurityConfig).
 * Este controlador solo expone quién tiene la sesión: Angular no puede leer las cookies HttpOnly,
 * así que pregunta aquí al cargar la aplicación.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @GetMapping("/me")
    public UsuarioSesionResponse usuarioActual(Authentication autenticacion) {
        return ManejadorRespuestasSeguridad.crearUsuarioSesion(autenticacion);
    }
}

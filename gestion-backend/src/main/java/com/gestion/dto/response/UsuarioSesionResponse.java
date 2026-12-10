package com.gestion.dto.response;

/** Datos del usuario con sesión iniciada que necesita el frontend (nunca la contraseña). */
public record UsuarioSesionResponse(String username, String rol) {
}

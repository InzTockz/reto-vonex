package com.gestion.dto.response;

/** Formato único de error que devuelve la API. */
public record ErrorResponse(int estado, String mensaje) {
}

package com.gestion.dto.response;

import java.util.Map;

/**
 * Formato único de error que devuelve la API.
 * errores: campo → mensaje, solo cuando hay datos inválidos (p. ej. "dni" → "El DNI debe tener exactamente 8 dígitos").
 */
public record ErrorResponse(int estado, String mensaje, Map<String, String> errores) {

    public ErrorResponse(int estado, String mensaje) {
        this(estado, mensaje, Map.of());
    }
}

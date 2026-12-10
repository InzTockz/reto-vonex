package com.gestion.dto.request;

/** Expresiones regulares de las reglas de negocio, en un solo lugar para reutilizarlas. */
public final class PatronesValidacion {

    /** Letras de cualquier idioma (incluye tildes y ñ) y espacios. */
    public static final String NOMBRE = "^[\\p{L} ]+$";

    /** DNI peruano: exactamente 8 dígitos (puede empezar con 0). */
    public static final String DNI = "^\\d{8}$";

    /** Celular peruano: 9 dígitos y empieza con 9. */
    public static final String CELULAR_PERU = "^9\\d{8}$";

    /** Exige dominio con punto (usuario@dominio.pe); @Email por sí solo acepta "usuario@dominio". */
    public static final String CORREO = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";

    private PatronesValidacion() {
    }
}

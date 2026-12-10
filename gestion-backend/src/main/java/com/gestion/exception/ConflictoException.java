package com.gestion.exception;

/** La operación choca con datos existentes, p. ej. un DNI ya registrado (HTTP 409). */
public class ConflictoException extends RuntimeException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}

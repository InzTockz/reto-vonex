package com.gestion.dto.request;

import com.gestion.entity.TipoContacto;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Datos que envía el frontend para crear o editar un contacto (la foto viaja aparte, como archivo).
 * Estas anotaciones son la primera barrera de validación; las reglas que necesitan la base de datos
 * (DNI único) o comparar elementos (repetidos) están en ContactoServiceImpl.
 */
public record ContactoRequest(

        @NotBlank(message = "Los nombres son obligatorios")
        @Size(min = 2, max = 100, message = "Los nombres deben tener entre 2 y 100 caracteres")
        @Pattern(regexp = PatronesValidacion.NOMBRE, message = "Los nombres solo pueden contener letras y espacios")
        String nombres,

        @NotBlank(message = "Los apellidos son obligatorios")
        @Size(min = 2, max = 100, message = "Los apellidos deben tener entre 2 y 100 caracteres")
        @Pattern(regexp = PatronesValidacion.NOMBRE, message = "Los apellidos solo pueden contener letras y espacios")
        String apellidos,

        @NotBlank(message = "El DNI es obligatorio")
        @Pattern(regexp = PatronesValidacion.DNI, message = "El DNI debe tener exactamente 8 dígitos")
        String dni,

        @NotNull(message = "El tipo de contacto es obligatorio (CLIENTE o PROVEEDOR)")
        TipoContacto tipo,

        @NotNull(message = "Debe registrar al menos un teléfono")
        @Size(min = 1, max = 5, message = "Debe registrar entre 1 y 5 teléfonos")
        List<@NotBlank(message = "El teléfono no puede estar vacío")
             @Pattern(regexp = PatronesValidacion.CELULAR_PERU,
                     message = "El teléfono debe ser un celular peruano de 9 dígitos que empiece con 9")
             String> telefonos,

        @NotNull(message = "Debe registrar al menos un correo")
        @Size(min = 1, max = 5, message = "Debe registrar entre 1 y 5 correos")
        List<@NotBlank(message = "El correo no puede estar vacío")
             @Email(regexp = PatronesValidacion.CORREO, message = "El correo no tiene un formato válido")
             @Size(max = 150, message = "El correo no debe superar los 150 caracteres")
             String> correos
) {
}

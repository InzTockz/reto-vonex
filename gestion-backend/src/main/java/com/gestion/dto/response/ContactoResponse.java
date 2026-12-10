package com.gestion.dto.response;

import com.gestion.entity.TipoContacto;

import java.time.LocalDateTime;
import java.util.List;

public record ContactoResponse(
        Long idContacto,
        String nombres,
        String apellidos,
        String dni,
        TipoContacto tipo,
        List<String> telefonos,
        List<String> correos,
        String fotoUrl,
        LocalDateTime creadoEn,
        LocalDateTime actualizadoEn
) {
}

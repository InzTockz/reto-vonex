package com.gestion.dto.response;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Página de resultados con un formato propio y estable. No se devuelve el Page de Spring directamente
 * porque su JSON expone detalles internos y puede cambiar entre versiones.
 */
public record PaginaResponse<T>(
        List<T> contenido,
        int pagina,
        int tamanio,
        long totalElementos,
        int totalPaginas
) {

    public static <T> PaginaResponse<T> desde(Page<T> pagina) {
        return new PaginaResponse<>(
                pagina.getContent(),
                pagina.getNumber(),
                pagina.getSize(),
                pagina.getTotalElements(),
                pagina.getTotalPages());
    }
}

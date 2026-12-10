package com.gestion.service;

import com.gestion.dto.request.ContactoRequest;
import com.gestion.dto.response.ContactoResponse;
import com.gestion.dto.response.PaginaResponse;
import com.gestion.storage.FotoArchivo;
import org.springframework.web.multipart.MultipartFile;

public interface ContactoService {

    /** Lista paginada, ordenada por apellidos y nombres. textoBusqueda vacío o null = todos. */
    PaginaResponse<ContactoResponse> listar(String textoBusqueda, int numeroPagina, int tamanioPagina);

    ContactoResponse obtener(Long idContacto);

    /** La foto es obligatoria al crear. */
    ContactoResponse crear(ContactoRequest datos, MultipartFile foto);

    /** Si foto es null o vacía, se conserva la foto actual. */
    ContactoResponse actualizar(Long idContacto, ContactoRequest datos, MultipartFile foto);

    void eliminar(Long idContacto);

    FotoArchivo obtenerFoto(Long idContacto);
}

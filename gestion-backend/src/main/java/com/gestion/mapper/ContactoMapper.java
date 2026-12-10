package com.gestion.mapper;

import com.gestion.dto.request.ContactoRequest;
import com.gestion.dto.response.ContactoResponse;
import com.gestion.entity.ContactoEntity;
import com.gestion.entity.CorreoEntity;
import com.gestion.entity.TelefonoEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

/**
 * unmappedTargetPolicy = ERROR: si se agrega un campo y nadie lo mapea, el proyecto no compila.
 * Así ningún dato se pierde en silencio.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ContactoMapper {

    @Mapping(target = "fotoUrl", expression = "java(construirUrlFoto(contacto))")
    ContactoResponse aResponse(ContactoEntity contacto);

    /**
     * Copia los datos simples del request sobre la entidad. Se ignoran:
     * - id, fechas: los generan la base de datos e Hibernate.
     * - foto: la gestiona FotoStorageService.
     * - telefonos, correos: se crean con ContactoEntity.reemplazarTelefonos/Correos para mantener la relación.
     */
    @Mapping(target = "idContacto", ignore = true)
    @Mapping(target = "foto", ignore = true)
    @Mapping(target = "creadoEn", ignore = true)
    @Mapping(target = "actualizadoEn", ignore = true)
    @Mapping(target = "telefonos", ignore = true)
    @Mapping(target = "correos", ignore = true)
    void actualizarEntidad(ContactoRequest datos, @MappingTarget ContactoEntity contacto);

    default String aNumero(TelefonoEntity telefono) {
        return telefono.getNumero();
    }

    default String aDireccion(CorreoEntity correo) {
        return correo.getCorreo();
    }

    /**
     * URL protegida de la foto. El parámetro v cambia cuando se reemplaza la foto: así el navegador
     * no muestra la versión anterior guardada en su caché.
     */
    default String construirUrlFoto(ContactoEntity contacto) {
        if (contacto.getFoto() == null) {
            return null;
        }
        String version = contacto.getFoto().substring(0, contacto.getFoto().lastIndexOf('.'));
        return "/api/contactos/" + contacto.getIdContacto() + "/foto?v=" + version;
    }
}

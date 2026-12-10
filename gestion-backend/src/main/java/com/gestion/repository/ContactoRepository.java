package com.gestion.repository;

import com.gestion.entity.ContactoEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ContactoRepository extends JpaRepository<ContactoEntity, Long> {

    boolean existsByDni(String dni);

    /** Al editar: indica si otro contacto (distinto al que se edita) ya usa este DNI. */
    boolean existsByDniAndIdContactoNot(String dni, Long idContacto);

    /**
     * Búsqueda paginada por nombre completo, apellidos o inicio del DNI.
     * Si textoBusqueda es null devuelve todos los contactos.
     * El parámetro va enlazado (:textoBusqueda), nunca concatenado en la consulta: así se evita la inyección SQL.
     */
    @Query("""
            SELECT contacto FROM ContactoEntity contacto
            WHERE :textoBusqueda IS NULL
               OR LOWER(CONCAT(contacto.nombres, ' ', contacto.apellidos)) LIKE LOWER(CONCAT('%', :textoBusqueda, '%'))
               OR LOWER(contacto.apellidos) LIKE LOWER(CONCAT('%', :textoBusqueda, '%'))
               OR contacto.dni LIKE CONCAT(:textoBusqueda, '%')
            """)
    Page<ContactoEntity> buscarPorTexto(@Param("textoBusqueda") String textoBusqueda, Pageable paginacion);
}

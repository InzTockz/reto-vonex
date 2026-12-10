package com.gestion.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Entity
@Table(name = "tbl_contacto")
@Getter
@Setter
@NoArgsConstructor
public class ContactoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_contacto")
    private Long idContacto;

    @Column(name = "nombres", nullable = false, length = 100)
    private String nombres;

    @Column(name = "apellidos", nullable = false, length = 100)
    private String apellidos;

    // String y no Integer: un DNI puede empezar con 0 y no se opera matemáticamente.
    @Column(name = "dni", nullable = false, unique = true, length = 8)
    private String dni;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 20)
    private TipoContacto tipo;

    // Nombre generado (UUID) del archivo guardado, nunca el nombre original subido por el usuario.
    @Column(name = "foto", length = 100)
    private String foto;

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime creadoEn;

    @UpdateTimestamp
    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;

    // orphanRemoval: si un teléfono sale de la lista, se borra de la base de datos.
    @OneToMany(mappedBy = "contacto", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TelefonoEntity> telefonos = new ArrayList<>();

    @OneToMany(mappedBy = "contacto", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CorreoEntity> correos = new ArrayList<>();

    /*
     * Único lugar donde se crean teléfonos y correos. No valida reglas de negocio (eso es del service):
     * solo garantiza dos cosas que JPA exige y que es fácil olvidar.
     *  1. Cada hijo apunta a este contacto (setContacto): sin eso, id_contacto se insertaría como NULL.
     *  2. Se vacía y rellena la MISMA lista (clear + add), nunca se reemplaza con setTelefonos(otraLista):
     *     con orphanRemoval, Hibernate lanzaría "A collection with orphan deletion was no longer referenced
     *     by the owning entity instance".
     */

    public void reemplazarTelefonos(Collection<String> numeros) {
        telefonos.clear();
        for (String numero : numeros) {
            TelefonoEntity telefono = new TelefonoEntity();
            telefono.setNumero(numero);
            telefono.setContacto(this);
            telefonos.add(telefono);
        }
    }

    public void reemplazarCorreos(Collection<String> direcciones) {
        correos.clear();
        for (String direccion : direcciones) {
            CorreoEntity correo = new CorreoEntity();
            correo.setCorreo(direccion);
            correo.setContacto(this);
            correos.add(correo);
        }
    }
}

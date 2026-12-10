package com.gestion.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "tbl_contactos")
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Data
public class ContactosEntity {

    @Id
    @Column(name = "id_contacto")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idContacto;

    @Column(name = "nombres", nullable = false, length = 100)
    private String nombres;

    @Column(name = "apellidos", nullable = false, length = 100)
    private String apellidos;

    @Column(name = "dni", nullable = false, length = 8)
    private Integer dni;

    @Column(name = "telefonos", nullable = false)
    private Set<Integer> telefonos = new HashSet<>();

    @Column(name = "correos", nullable = false)
    private Set<String> correos = new HashSet<>();

    @Column(name = "foto_url")
    private String fotoUrl;
}

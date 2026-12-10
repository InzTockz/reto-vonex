package com.gestion.repository;

import com.gestion.entity.UsuariosEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<UsuariosEntity, Long> {
}

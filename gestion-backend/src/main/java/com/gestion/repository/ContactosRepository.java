package com.gestion.repository;

import com.gestion.entity.ContactosEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContactosRepository extends JpaRepository<ContactosEntity, Long> {
}

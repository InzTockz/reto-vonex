package com.gestion.service;

public interface UsuarioService {

    /**
     * Crea el primer administrador si la tabla de usuarios está vacía.
     * Si ya existe algún usuario no hace nada, para no sobrescribir datos en cada arranque.
     */
    void crearAdministradorInicialSiNoExiste(String username, String password);
}

package com.gestion.config;

import com.gestion.service.UsuarioService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Al arrancar, crea el administrador inicial con las credenciales de las variables de entorno.
 * Así ninguna contraseña queda escrita en el código ni en las migraciones.
 */
@Configuration
public class UsuarioInicialConfig {

    @Bean
    public ApplicationRunner crearUsuarioInicial(
            UsuarioService usuarioService,
            @Value("${app.usuario-inicial.username}") String username,
            @Value("${app.usuario-inicial.password}") String password) {
        return argumentos -> usuarioService.crearAdministradorInicialSiNoExiste(username, password);
    }
}

package com.gestion.service.serviceimpl;

import com.gestion.entity.Roles;
import com.gestion.entity.UsuarioEntity;
import com.gestion.repository.UsuarioRepository;
import com.gestion.service.UsuarioService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class UsuarioServiceImpl implements UsuarioService {

    private static final int LONGITUD_MINIMA_PASSWORD = 8;

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void crearAdministradorInicialSiNoExiste(String username, String password) {
        if (usuarioRepository.count() > 0) {
            return;
        }
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            log.warn("No hay usuarios y no se definieron APP_ADMIN_USERNAME / APP_ADMIN_PASSWORD: nadie podrá iniciar sesión.");
            return;
        }
        if (password.length() < LONGITUD_MINIMA_PASSWORD) {
            throw new IllegalStateException(
                    "APP_ADMIN_PASSWORD debe tener al menos " + LONGITUD_MINIMA_PASSWORD + " caracteres");
        }

        UsuarioEntity administrador = new UsuarioEntity();
        administrador.setUsername(username.trim());
        administrador.setPassword(passwordEncoder.encode(password));
        administrador.setRol(Roles.ADMINISTRADOR);
        administrador.setEstado(true);
        usuarioRepository.save(administrador);

        log.info("Usuario administrador inicial '{}' creado.", administrador.getUsername());
    }
}

package com.gestion;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class GestionBackendApplicationTests {

    /** Arranca la aplicación completa: Flyway aplica las migraciones y Hibernate valida el esquema. */
    @Test
    void contextLoads() {
    }
}

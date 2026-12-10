-- Tokens de "recordar sesión" (remember-me) de Spring Security: PersistentTokenBasedRememberMeServices.
-- series: identifica un inicio de sesión en un navegador; no cambia.
-- token:  valor de un solo uso; cambia cada vez que la cookie se usa para reabrir la sesión.
-- No es una entidad JPA: la lee y escribe JdbcTokenRepositoryImpl con SQL propio.
CREATE TABLE persistent_logins (
    username  VARCHAR(64) NOT NULL,
    series    VARCHAR(64) NOT NULL,
    token     VARCHAR(64) NOT NULL,
    last_used TIMESTAMP   NOT NULL,
    CONSTRAINT pk_persistent_logins PRIMARY KEY (series)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

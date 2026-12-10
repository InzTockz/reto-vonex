-- Esquema inicial del gestor de contactos.
-- Flyway ejecuta este archivo una sola vez y lo registra en flyway_schema_history.
-- Nunca se edita una migración ya aplicada: los cambios van en una nueva (V2__..., V3__...).

CREATE TABLE tbl_usuario (
    id_usuario BIGINT       NOT NULL AUTO_INCREMENT,
    username   VARCHAR(50)  NOT NULL,
    password   VARCHAR(100) NOT NULL,
    rol        VARCHAR(20)  NOT NULL,
    estado     BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_usuario PRIMARY KEY (id_usuario),
    CONSTRAINT uk_usuario_username UNIQUE (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE tbl_contacto (
    id_contacto    BIGINT       NOT NULL AUTO_INCREMENT,
    nombres        VARCHAR(100) NOT NULL,
    apellidos      VARCHAR(100) NOT NULL,
    dni            VARCHAR(8)   NOT NULL,
    tipo           VARCHAR(20)  NOT NULL,
    foto           VARCHAR(100) NULL,
    creado_en      DATETIME(6)  NOT NULL,
    actualizado_en DATETIME(6)  NOT NULL,
    CONSTRAINT pk_contacto PRIMARY KEY (id_contacto),
    -- Garantía final contra DNI duplicados, aunque el service ya lo valide.
    CONSTRAINT uk_contacto_dni UNIQUE (dni)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE tbl_contacto_telefono (
    id_telefono BIGINT     NOT NULL AUTO_INCREMENT,
    id_contacto BIGINT     NOT NULL,
    numero      VARCHAR(9) NOT NULL,
    CONSTRAINT pk_contacto_telefono PRIMARY KEY (id_telefono),
    CONSTRAINT fk_telefono_contacto FOREIGN KEY (id_contacto)
        REFERENCES tbl_contacto (id_contacto) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE tbl_contacto_correo (
    id_correo   BIGINT       NOT NULL AUTO_INCREMENT,
    id_contacto BIGINT       NOT NULL,
    correo      VARCHAR(150) NOT NULL,
    CONSTRAINT pk_contacto_correo PRIMARY KEY (id_correo),
    CONSTRAINT fk_correo_contacto FOREIGN KEY (id_contacto)
        REFERENCES tbl_contacto (id_contacto) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

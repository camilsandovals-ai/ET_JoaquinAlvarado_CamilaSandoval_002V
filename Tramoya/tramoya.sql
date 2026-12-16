-- ============================================================
-- Atelier de vestuario escénico Tramoya - Script de base de datos
-- Crea la base de datos completa. Al ejecutarlo de nuevo,
-- se borra y se recrea (se pierden los datos guardados).
-- ============================================================

DROP DATABASE IF EXISTS tramoya;
CREATE DATABASE tramoya CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE tramoya;

-- Catálogo de tipos de encargo.
-- Los IDs 1 y 2 los usa la aplicación (EncargoMySqlDAO): no cambiarlos.
CREATE TABLE tipo_encargo (
    id     INT         NOT NULL,
    nombre VARCHAR(20) NOT NULL,
    CONSTRAINT pk_tipo_encargo PRIMARY KEY (id),
    CONSTRAINT uq_tipo_encargo_nombre UNIQUE (nombre)
) ENGINE=InnoDB;

INSERT INTO tipo_encargo (id, nombre) VALUES
    (1, 'Confección'),
    (2, 'Ajuste');

CREATE TABLE agrupacion (
    codigo VARCHAR(7)  NOT NULL,
    nombre VARCHAR(80) NOT NULL,
    CONSTRAINT pk_agrupacion PRIMARY KEY (codigo),
    CONSTRAINT ck_agrupacion_codigo CHECK (codigo REGEXP '^AGR-[0-9]{3}$'),
    CONSTRAINT ck_agrupacion_nombre CHECK (CHAR_LENGTH(TRIM(nombre)) > 0)
) ENGINE=InnoDB;

-- C1. Encargos: datos comunes obligatorios; los propios de cada tipo
CREATE TABLE encargo (
    codigo            VARCHAR(8)   NOT NULL,
    tipo_id           INT          NOT NULL,
    agrupacion_codigo VARCHAR(7)   NOT NULL,
    descripcion       VARCHAR(150) NOT NULL,
    fecha_registro    DATE         NOT NULL,
    unidades          INT          NOT NULL,
    estado            VARCHAR(15)  NOT NULL DEFAULT 'Registrado',
    prenda            VARCHAR(10)  NULL,      -- solo Confección
    metros_tela       DECIMAL(4,2) NULL,      -- solo Confección
    tipo_ajuste       VARCHAR(10)  NULL,      -- solo Ajuste
    zonas             INT          NULL,      -- solo Ajuste
    CONSTRAINT pk_encargo PRIMARY KEY (codigo),
    CONSTRAINT fk_encargo_tipo FOREIGN KEY (tipo_id)
        REFERENCES tipo_encargo(id),
    CONSTRAINT fk_encargo_agrupacion FOREIGN KEY (agrupacion_codigo)
        REFERENCES agrupacion(codigo),
    -- C5. Código VES-0000
    CONSTRAINT ck_encargo_codigo CHECK (codigo REGEXP '^VES-[0-9]{4}$'),
    -- C7. Validaciones
    CONSTRAINT ck_encargo_descripcion CHECK (CHAR_LENGTH(TRIM(descripcion)) > 0),
    CONSTRAINT ck_encargo_unidades CHECK (unidades BETWEEN 1 AND 10),
    -- C6. Estados (lista cerrada)
    CONSTRAINT ck_encargo_estado CHECK (estado IN ('Registrado', 'En proceso', 'Listo', 'Cerrado')),
    -- Datos propios según el tipo
    CONSTRAINT ck_encargo_datos_tipo CHECK (
        (tipo_id = 1
         AND prenda IN ('Vestido', 'Chaqueta', 'Pantalón')
         AND metros_tela BETWEEN 0.5 AND 8
         AND tipo_ajuste IS NULL AND zonas IS NULL)
        OR
        (tipo_id = 2
         AND tipo_ajuste IN ('Basta', 'Cintura', 'Mangas')
         AND zonas BETWEEN 1 AND 4
         AND prenda IS NULL AND metros_tela IS NULL)
    )
) ENGINE=InnoDB;

-- Comprobaciones de estructura y catálogo.
SELECT * FROM tipo_encargo;
SELECT * FROM agrupacion ORDER BY codigo;
SELECT * FROM encargo ORDER BY codigo;

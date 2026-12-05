-- =====================================================================
-- EurekaBank Mashup - Parte 2: Pagos mediante códigos QR
-- Ejecutar después de 01_schema.sql.
--
-- Cambios respecto al taller (para que pase hbm2ddl.auto=validate):
--   codigos_qr.token  CHAR(36) -> VARCHAR(36)
--   pagos.moneda      CHAR(3)  -> VARCHAR(3)
-- =====================================================================

-- Fuerza UTF-8 aunque el cliente use otra codificación (evita "PÃ©rez").
SET NAMES utf8mb4;

USE eurekabank_db;

-- ---------------------------------------------------------------------
-- ESTABLECIMIENTOS: comercios que reciben pagos. Cada uno tiene una
-- cuenta receptora en la tabla cuentas (una cuenta por comercio).
-- ---------------------------------------------------------------------
CREATE TABLE establecimientos (
    id_establecimiento BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL,
    ruc VARCHAR(20) NOT NULL UNIQUE,
    direccion VARCHAR(200),
    telefono VARCHAR(20),
    correo VARCHAR(120),
    id_cuenta_receptora BIGINT NOT NULL,
    estado VARCHAR(20) NOT NULL DEFAULT 'ACTIVO',
    fecha_registro TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_establecimiento_cuenta
    FOREIGN KEY (id_cuenta_receptora)
    REFERENCES cuentas(id_cuenta),

    CONSTRAINT uq_cuenta_comercio
    UNIQUE (id_cuenta_receptora)
);

-- ---------------------------------------------------------------------
-- CODIGOS_QR: el QR solo contiene EUREKABANK|PAY|<token UUID>.
-- Nunca números de cuenta ni datos personales.
-- ---------------------------------------------------------------------
CREATE TABLE codigos_qr (
    id_qr BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_establecimiento BIGINT NOT NULL,
    token VARCHAR(36) NOT NULL UNIQUE,
    estado VARCHAR(20) NOT NULL DEFAULT 'ACTIVO',
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    fecha_expiracion DATETIME NULL,

    CONSTRAINT fk_qr_establecimiento
    FOREIGN KEY (id_establecimiento)
    REFERENCES establecimientos(id_establecimiento)
);

-- ---------------------------------------------------------------------
-- PAGOS: clave_idempotencia UNIQUE impide procesar dos veces el mismo pago.
-- ---------------------------------------------------------------------
CREATE TABLE pagos (
    id_pago BIGINT AUTO_INCREMENT PRIMARY KEY,
    referencia VARCHAR(50) NOT NULL UNIQUE,
    id_cliente BIGINT NOT NULL,
    id_cuenta_origen BIGINT NOT NULL,
    id_establecimiento BIGINT NOT NULL,
    id_qr BIGINT NOT NULL,
    importe DECIMAL(15,2) NOT NULL,
    moneda VARCHAR(3) NOT NULL DEFAULT 'USD',
    estado VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
    clave_idempotencia VARCHAR(64) NOT NULL UNIQUE,
    fecha_pago TIMESTAMP NULL,
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_pago_cliente
    FOREIGN KEY (id_cliente)
    REFERENCES clientes(id_cliente),

    CONSTRAINT fk_pago_cuenta
    FOREIGN KEY (id_cuenta_origen)
    REFERENCES cuentas(id_cuenta),

    CONSTRAINT fk_pago_establecimiento
    FOREIGN KEY (id_establecimiento)
    REFERENCES establecimientos(id_establecimiento),

    CONSTRAINT fk_pago_qr
    FOREIGN KEY (id_qr)
    REFERENCES codigos_qr(id_qr),

    CONSTRAINT chk_pago_importe
    CHECK (importe > 0)
);

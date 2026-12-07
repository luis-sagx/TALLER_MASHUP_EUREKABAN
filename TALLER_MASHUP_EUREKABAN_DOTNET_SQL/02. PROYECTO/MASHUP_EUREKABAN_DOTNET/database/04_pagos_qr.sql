-- =====================================================================
-- EurekaBank Mashup - Parte 2: Pagos mediante códigos QR (SQL Server)
-- Ejecutar después de 01_schema.sql.
-- =====================================================================

USE eurekabank_db;
GO

-- ---------------------------------------------------------------------
-- ESTABLECIMIENTOS: comercios que reciben pagos. Cada uno tiene una
-- cuenta receptora en la tabla cuentas (una cuenta por comercio).
-- ---------------------------------------------------------------------
CREATE TABLE establecimientos (
    id_establecimiento BIGINT IDENTITY(1,1) PRIMARY KEY,
    nombre NVARCHAR(120) NOT NULL,
    ruc NVARCHAR(20) NOT NULL UNIQUE,
    direccion NVARCHAR(200),
    telefono NVARCHAR(20),
    correo NVARCHAR(120),
    id_cuenta_receptora BIGINT NOT NULL,
    estado NVARCHAR(20) NOT NULL DEFAULT N'ACTIVO',
    fecha_registro DATETIME2(0) NOT NULL DEFAULT SYSDATETIME(),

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
    id_qr BIGINT IDENTITY(1,1) PRIMARY KEY,
    id_establecimiento BIGINT NOT NULL,
    token NVARCHAR(36) NOT NULL UNIQUE,
    estado NVARCHAR(20) NOT NULL DEFAULT N'ACTIVO',
    fecha_creacion DATETIME2(0) NOT NULL DEFAULT SYSDATETIME(),
    fecha_expiracion DATETIME2(0) NULL,

    CONSTRAINT fk_qr_establecimiento
    FOREIGN KEY (id_establecimiento)
    REFERENCES establecimientos(id_establecimiento)
);

-- ---------------------------------------------------------------------
-- PAGOS: clave_idempotencia UNIQUE impide procesar dos veces el mismo pago.
-- ---------------------------------------------------------------------
CREATE TABLE pagos (
    id_pago BIGINT IDENTITY(1,1) PRIMARY KEY,
    referencia NVARCHAR(50) NOT NULL UNIQUE,
    id_cliente BIGINT NOT NULL,
    id_cuenta_origen BIGINT NOT NULL,
    id_establecimiento BIGINT NOT NULL,
    id_qr BIGINT NOT NULL,
    importe DECIMAL(15,2) NOT NULL,
    moneda NVARCHAR(3) NOT NULL DEFAULT N'USD',
    estado NVARCHAR(20) NOT NULL DEFAULT N'PENDIENTE',
    clave_idempotencia NVARCHAR(64) NOT NULL UNIQUE,
    fecha_pago DATETIME2(0) NULL,
    fecha_creacion DATETIME2(0) NOT NULL DEFAULT SYSDATETIME(),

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
GO

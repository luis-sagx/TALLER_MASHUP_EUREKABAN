-- =====================================================================
-- EurekaBank Mashup - Esquema base (SQL Server / Amazon RDS for SQL Server)
-- Ejecutar conectado a la instancia RDS con el usuario maestro (admin).
--
-- Equivalencias con la versión MySQL:
--   AUTO_INCREMENT -> IDENTITY(1,1)      BOOLEAN   -> BIT
--   TIMESTAMP      -> DATETIME2          VARCHAR   -> NVARCHAR (tildes/ñ)
--   (en SQL Server TIMESTAMP es rowversion, no una fecha)
-- =====================================================================

IF DB_ID(N'eurekabank_db') IS NULL
    CREATE DATABASE eurekabank_db;
GO

USE eurekabank_db;
GO

-- ---------------------------------------------------------------------
-- CLIENTES
-- ---------------------------------------------------------------------
CREATE TABLE clientes (
    id_cliente BIGINT IDENTITY(1,1) PRIMARY KEY,
    identificacion NVARCHAR(20) NOT NULL UNIQUE,
    nombre NVARCHAR(80) NOT NULL,
    apellido NVARCHAR(80) NOT NULL,
    correo NVARCHAR(120) NOT NULL UNIQUE,
    telefono NVARCHAR(20),
    fecha_registro DATETIME2(0) NOT NULL DEFAULT SYSDATETIME()
);

-- ---------------------------------------------------------------------
-- USUARIOS (credenciales; password_hash = BCrypt, nunca texto plano)
-- ---------------------------------------------------------------------
CREATE TABLE usuarios (
    id_usuario BIGINT IDENTITY(1,1) PRIMARY KEY,
    id_cliente BIGINT NOT NULL UNIQUE,
    username NVARCHAR(50) NOT NULL UNIQUE,
    password_hash NVARCHAR(255) NOT NULL,
    rol NVARCHAR(20) NOT NULL DEFAULT N'CLIENTE',
    activo BIT NOT NULL DEFAULT 1,

    CONSTRAINT fk_usuario_cliente
    FOREIGN KEY (id_cliente)
    REFERENCES clientes(id_cliente)
);

-- ---------------------------------------------------------------------
-- CUENTAS
-- ---------------------------------------------------------------------
CREATE TABLE cuentas (
    id_cuenta BIGINT IDENTITY(1,1) PRIMARY KEY,
    id_cliente BIGINT NOT NULL,
    numero_cuenta NVARCHAR(30) NOT NULL UNIQUE,
    tipo NVARCHAR(30) NOT NULL,
    saldo DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    moneda NVARCHAR(3) NOT NULL DEFAULT N'USD',
    estado NVARCHAR(20) NOT NULL DEFAULT N'ACTIVA',

    CONSTRAINT fk_cuenta_cliente
    FOREIGN KEY (id_cliente)
    REFERENCES clientes(id_cliente)
);

-- ---------------------------------------------------------------------
-- MOVIMIENTOS
-- ---------------------------------------------------------------------
CREATE TABLE movimientos (
    id_movimiento BIGINT IDENTITY(1,1) PRIMARY KEY,
    id_cuenta BIGINT NOT NULL,
    tipo NVARCHAR(20) NOT NULL,
    valor DECIMAL(15,2) NOT NULL,
    fecha DATETIME2(0) NOT NULL DEFAULT SYSDATETIME(),
    descripcion NVARCHAR(255),
    saldo_resultante DECIMAL(15,2) NOT NULL,

    CONSTRAINT fk_movimiento_cuenta
    FOREIGN KEY (id_cuenta)
    REFERENCES cuentas(id_cuenta)
);
GO

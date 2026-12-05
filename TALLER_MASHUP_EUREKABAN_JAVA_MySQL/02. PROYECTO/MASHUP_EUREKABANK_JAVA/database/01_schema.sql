-- =====================================================================
-- EurekaBank Mashup - Esquema base (MySQL 8 / Amazon RDS for MySQL)
-- Ejecutar conectado a la instancia RDS con el usuario administrador.
-- =====================================================================

-- Fuerza UTF-8 aunque el cliente use otra codificación (evita "PÃ©rez").
SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS eurekabank_db
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

USE eurekabank_db;

-- ---------------------------------------------------------------------
-- CLIENTES
-- ---------------------------------------------------------------------
CREATE TABLE clientes (
    id_cliente BIGINT AUTO_INCREMENT PRIMARY KEY,
    identificacion VARCHAR(20) NOT NULL UNIQUE,
    nombre VARCHAR(80) NOT NULL,
    apellido VARCHAR(80) NOT NULL,
    correo VARCHAR(120) NOT NULL UNIQUE,
    telefono VARCHAR(20),
    fecha_registro TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ---------------------------------------------------------------------
-- USUARIOS (credenciales; password_hash = BCrypt, nunca texto plano)
-- ---------------------------------------------------------------------
CREATE TABLE usuarios (
    id_usuario BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_cliente BIGINT NOT NULL UNIQUE,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    rol VARCHAR(20) NOT NULL DEFAULT 'CLIENTE',
    activo BOOLEAN NOT NULL DEFAULT TRUE,

    CONSTRAINT fk_usuario_cliente
    FOREIGN KEY (id_cliente)
    REFERENCES clientes(id_cliente)
);

-- ---------------------------------------------------------------------
-- CUENTAS
-- moneda es VARCHAR(3) (el taller usa CHAR(3)): con CHAR, la validación
-- de Hibernate (hbm2ddl.auto=validate) falla porque String -> VARCHAR.
-- ---------------------------------------------------------------------
CREATE TABLE cuentas (
    id_cuenta BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_cliente BIGINT NOT NULL,
    numero_cuenta VARCHAR(30) NOT NULL UNIQUE,
    tipo VARCHAR(30) NOT NULL,
    saldo DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    moneda VARCHAR(3) NOT NULL DEFAULT 'USD',
    estado VARCHAR(20) NOT NULL DEFAULT 'ACTIVA',

    CONSTRAINT fk_cuenta_cliente
    FOREIGN KEY (id_cliente)
    REFERENCES clientes(id_cliente)
);

-- ---------------------------------------------------------------------
-- MOVIMIENTOS
-- ---------------------------------------------------------------------
CREATE TABLE movimientos (
    id_movimiento BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_cuenta BIGINT NOT NULL,
    tipo VARCHAR(20) NOT NULL,
    valor DECIMAL(15,2) NOT NULL,
    fecha TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    descripcion VARCHAR(255),
    saldo_resultante DECIMAL(15,2) NOT NULL,

    CONSTRAINT fk_movimiento_cuenta
    FOREIGN KEY (id_cuenta)
    REFERENCES cuentas(id_cuenta)
);

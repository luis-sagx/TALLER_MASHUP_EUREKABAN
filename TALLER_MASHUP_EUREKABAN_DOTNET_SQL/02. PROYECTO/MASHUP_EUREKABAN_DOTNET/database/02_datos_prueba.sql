-- =====================================================================
-- EurekaBank Mashup - Datos de prueba
-- Contraseñas de prueba (hash BCrypt real, cost 12):
--   jperez   -> Eureka123*
--   mlopez   -> Eureka123*
--   admin    -> Admin123*
-- =====================================================================

-- Fuerza UTF-8 aunque el cliente use otra codificación (evita "PÃ©rez").
SET NAMES utf8mb4;

USE eurekabank_db;

INSERT INTO clientes
(identificacion, nombre, apellido, correo, telefono)
VALUES
('1712345678', 'Juan',  'Pérez', 'juan@gmail.com',  '0991234567'),
('1723456789', 'María', 'López', 'maria@gmail.com', '0987654321'),
('1700000001', 'Administrador', 'EurekaBank', 'admin@eurekabank.com', '022000000');

INSERT INTO usuarios
(id_cliente, username, password_hash, rol)
VALUES
(1, 'jperez', '$2a$12$t06o5VFGq.s3bXURDtfU9eoRn1HnKw1dqXWA0J232dirYVoe6UMg2', 'CLIENTE'),
(2, 'mlopez', '$2a$12$t06o5VFGq.s3bXURDtfU9eoRn1HnKw1dqXWA0J232dirYVoe6UMg2', 'CLIENTE'),
(3, 'admin',  '$2a$12$cGAYl2u828P18FmButuoJ.66YsY0g06xi24LPTH7kElRxWrVUNwYO', 'ADMIN');

INSERT INTO cuentas
(id_cliente, numero_cuenta, tipo, saldo, moneda)
VALUES
(1, '22000012345', 'AHORROS',   2500.00, 'USD'),
(1, '22000012346', 'CORRIENTE', 1200.00, 'USD'),
(2, '22000067890', 'AHORROS',    800.00, 'USD'),
(3, '22000099999', 'AHORROS',   2500.00, 'USD');

-- El saldo_resultante de cada movimiento cuadra con el saldo actual de la cuenta.
INSERT INTO movimientos
(id_cuenta, tipo, valor, descripcion, saldo_resultante)
VALUES
(1, 'DEPOSITO', 2500.00, 'Depósito inicial de prueba', 2500.00),
(2, 'DEPOSITO', 1500.00, 'Depósito inicial de prueba', 1500.00),
(2, 'RETIRO',    300.00, 'Retiro en cajero',           1200.00),
(3, 'DEPOSITO',  800.00, 'Depósito inicial de prueba',  800.00),
(4, 'DEPOSITO', 2500.00, 'Depósito inicial de prueba', 2500.00);

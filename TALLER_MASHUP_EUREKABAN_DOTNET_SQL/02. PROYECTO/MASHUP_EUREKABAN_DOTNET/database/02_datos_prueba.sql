-- =====================================================================
-- EurekaBank Mashup - Datos de prueba (SQL Server)
-- Contraseñas de prueba (hash BCrypt real, cost 12):
--   jperez   -> Eureka123*
--   mlopez   -> Eureka123*
--   admin    -> Admin123*
-- Los literales con tildes llevan prefijo N'...' (Unicode).
-- =====================================================================

USE eurekabank_db;
GO

INSERT INTO clientes
(identificacion, nombre, apellido, correo, telefono)
VALUES
(N'1712345678', N'Juan',  N'Pérez', N'juan@gmail.com',  N'0991234567'),
(N'1723456789', N'María', N'López', N'maria@gmail.com', N'0987654321'),
(N'1700000001', N'Administrador', N'EurekaBank', N'admin@eurekabank.com', N'022000000');

INSERT INTO usuarios
(id_cliente, username, password_hash, rol)
VALUES
(1, N'jperez', N'$2a$12$t06o5VFGq.s3bXURDtfU9eoRn1HnKw1dqXWA0J232dirYVoe6UMg2', N'CLIENTE'),
(2, N'mlopez', N'$2a$12$t06o5VFGq.s3bXURDtfU9eoRn1HnKw1dqXWA0J232dirYVoe6UMg2', N'CLIENTE'),
(3, N'admin',  N'$2a$12$cGAYl2u828P18FmButuoJ.66YsY0g06xi24LPTH7kElRxWrVUNwYO', N'ADMIN');

INSERT INTO cuentas
(id_cliente, numero_cuenta, tipo, saldo, moneda)
VALUES
(1, N'22000012345', N'AHORROS',   2500.00, N'USD'),
(1, N'22000012346', N'CORRIENTE', 1200.00, N'USD'),
(2, N'22000067890', N'AHORROS',    800.00, N'USD'),
(3, N'22000099999', N'AHORROS',   2500.00, N'USD');

-- El saldo_resultante de cada movimiento cuadra con el saldo actual de la cuenta.
INSERT INTO movimientos
(id_cuenta, tipo, valor, descripcion, saldo_resultante)
VALUES
(1, N'DEPOSITO', 2500.00, N'Depósito inicial de prueba', 2500.00),
(2, N'DEPOSITO', 1500.00, N'Depósito inicial de prueba', 1500.00),
(2, N'RETIRO',    300.00, N'Retiro en cajero',           1200.00),
(3, N'DEPOSITO',  800.00, N'Depósito inicial de prueba',  800.00),
(4, N'DEPOSITO', 2500.00, N'Depósito inicial de prueba', 2500.00);
GO

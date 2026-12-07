-- =====================================================================
-- EurekaBank Mashup - Datos de prueba de Pagos QR (SQL Server)
-- Ejecutar después de 02_datos_prueba.sql y 04_pagos_qr.sql.
--
-- Los ids se buscan con subconsultas, porque 02_datos_prueba.sql ya creó 3 clientes.
--
-- QR de prueba (para escribir el token a mano en "Pagar mediante QR"):
--   ACTIVO   : 3f1c9a2e-5b7d-4e8a-9c6f-1a2b3c4d5e6f
--   INACTIVO : 00000000-0000-4000-8000-000000000001   (prueba QR03)
--   EXPIRADO : 00000000-0000-4000-8000-000000000002   (prueba QR04)
-- =====================================================================

USE eurekabank_db;
GO

-- Titular comercial y su cuenta receptora
INSERT INTO clientes
(identificacion, nombre, apellido, correo, telefono)
VALUES
(N'1799999999001', N'Supermercado', N'Los Andes',
 N'pagos@losandes.example', N'022345678');

INSERT INTO cuentas
(id_cliente, numero_cuenta, tipo, saldo, moneda, estado)
SELECT id_cliente, N'99000012345', N'COMERCIAL', 1000.00, N'USD', N'ACTIVA'
FROM clientes WHERE identificacion = N'1799999999001';

-- Establecimiento
INSERT INTO establecimientos
(nombre, ruc, direccion, telefono, correo, id_cuenta_receptora)
SELECT N'Supermercado Los Andes', N'1799999999001',
       N'Av. Principal y Calle Central', N'022345678',
       N'pagos@losandes.example', id_cuenta
FROM cuentas WHERE numero_cuenta = N'99000012345';

-- Códigos QR
INSERT INTO codigos_qr (id_establecimiento, token, estado, fecha_expiracion)
SELECT id_establecimiento, N'3f1c9a2e-5b7d-4e8a-9c6f-1a2b3c4d5e6f', N'ACTIVO', NULL
FROM establecimientos WHERE ruc = N'1799999999001';

INSERT INTO codigos_qr (id_establecimiento, token, estado, fecha_expiracion)
SELECT id_establecimiento, N'00000000-0000-4000-8000-000000000001', N'INACTIVO', NULL
FROM establecimientos WHERE ruc = N'1799999999001';

INSERT INTO codigos_qr (id_establecimiento, token, estado, fecha_expiracion)
SELECT id_establecimiento, N'00000000-0000-4000-8000-000000000002', N'ACTIVO', '2025-01-01T00:00:00'
FROM establecimientos WHERE ruc = N'1799999999001';
GO

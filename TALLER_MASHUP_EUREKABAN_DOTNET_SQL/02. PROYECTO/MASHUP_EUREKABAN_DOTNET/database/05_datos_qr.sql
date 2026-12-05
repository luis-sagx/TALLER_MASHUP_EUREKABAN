-- =====================================================================
-- EurekaBank Mashup - Datos de prueba de Pagos QR
-- Ejecutar después de 02_datos_prueba.sql y 04_pagos_qr.sql.
--
-- A diferencia del taller (que usa id_cliente = 2 fijo), aquí los ids se
-- buscan con subconsultas, porque 02_datos_prueba.sql ya creó 3 clientes.
--
-- QR de prueba (para escribir el token a mano en "Pagar mediante QR"):
--   ACTIVO   : 3f1c9a2e-5b7d-4e8a-9c6f-1a2b3c4d5e6f
--   INACTIVO : 00000000-0000-4000-8000-000000000001   (prueba QR03)
--   EXPIRADO : 00000000-0000-4000-8000-000000000002   (prueba QR04)
-- =====================================================================

-- Fuerza UTF-8 aunque el cliente use otra codificación (evita "PÃ©rez").
SET NAMES utf8mb4;

USE eurekabank_db;

-- Titular comercial y su cuenta receptora
INSERT INTO clientes
(identificacion, nombre, apellido, correo, telefono)
VALUES
('1799999999001', 'Supermercado', 'Los Andes',
 'pagos@losandes.example', '022345678');

INSERT INTO cuentas
(id_cliente, numero_cuenta, tipo, saldo, moneda, estado)
SELECT id_cliente, '99000012345', 'COMERCIAL', 1000.00, 'USD', 'ACTIVA'
FROM clientes WHERE identificacion = '1799999999001';

-- Establecimiento
INSERT INTO establecimientos
(nombre, ruc, direccion, telefono, correo, id_cuenta_receptora)
SELECT 'Supermercado Los Andes', '1799999999001',
       'Av. Principal y Calle Central', '022345678',
       'pagos@losandes.example', id_cuenta
FROM cuentas WHERE numero_cuenta = '99000012345';

-- Códigos QR
INSERT INTO codigos_qr (id_establecimiento, token, estado, fecha_expiracion)
SELECT id_establecimiento, '3f1c9a2e-5b7d-4e8a-9c6f-1a2b3c4d5e6f', 'ACTIVO', NULL
FROM establecimientos WHERE ruc = '1799999999001';

INSERT INTO codigos_qr (id_establecimiento, token, estado, fecha_expiracion)
SELECT id_establecimiento, '00000000-0000-4000-8000-000000000001', 'INACTIVO', NULL
FROM establecimientos WHERE ruc = '1799999999001';

INSERT INTO codigos_qr (id_establecimiento, token, estado, fecha_expiracion)
SELECT id_establecimiento, '00000000-0000-4000-8000-000000000002', 'ACTIVO', '2025-01-01 00:00:00'
FROM establecimientos WHERE ruc = '1799999999001';

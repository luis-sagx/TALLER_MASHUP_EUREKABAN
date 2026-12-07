-- =====================================================================
-- EurekaBank Mashup - Parte 3: Agencias y mejor ruta (SQL Server)
-- Ejecutar después de 01_schema.sql.
--
-- estado es NVARCHAR(20) + CHECK (SQL Server no tiene ENUM).
-- Las agencias son datos ilustrativos, no sucursales reales.
-- =====================================================================

USE eurekabank_db;
GO

CREATE TABLE agencias (
    id_agencia BIGINT IDENTITY(1,1) PRIMARY KEY,
    codigo NVARCHAR(15) NOT NULL UNIQUE,
    nombre NVARCHAR(100) NOT NULL,
    direccion NVARCHAR(200) NOT NULL,
    ciudad NVARCHAR(80) NOT NULL,
    provincia NVARCHAR(80) NOT NULL,
    telefono NVARCHAR(20),
    correo NVARCHAR(120),
    latitud DECIMAL(10,7) NOT NULL,
    longitud DECIMAL(10,7) NOT NULL,
    horario NVARCHAR(150),
    servicios NVARCHAR(500),
    estado NVARCHAR(20) NOT NULL DEFAULT N'ACTIVA',
    fecha_registro DATETIME2(0) NOT NULL DEFAULT SYSDATETIME(),

    CONSTRAINT chk_agencia_estado CHECK (estado IN (N'ACTIVA', N'INACTIVA')),
    INDEX idx_agencia_estado (estado)
);
GO

-- Agencias del taller (Código 34) y dos más para tener rutas variadas en Quito.
INSERT INTO agencias
(codigo, nombre, direccion, ciudad, provincia, telefono, correo,
 latitud, longitud, horario, servicios, estado)
VALUES
(N'AGE001', N'Agencia EurekaBank Centro', N'Centro de Quito', N'Quito', N'Pichincha',
 N'022345678', N'centro@eurekabank.com', -0.220164, -78.512327,
 N'Lunes a viernes 09:00-17:00', N'Cajeros, depósitos, retiros, créditos', N'ACTIVA'),

(N'AGE002', N'Agencia EurekaBank Norte', N'Sector norte de Quito', N'Quito', N'Pichincha',
 N'022345679', N'norte@eurekabank.com', -0.151820, -78.484120,
 N'Lunes a viernes 09:00-17:00', N'Cajeros, depósitos, retiros, atención al cliente', N'ACTIVA'),

(N'AGE003', N'Agencia EurekaBank Valle', N'Sector del Valle de Los Chillos', N'Quito', N'Pichincha',
 N'022345680', N'valle@eurekabank.com', -0.292000, -78.459000,
 N'Lunes a viernes 09:00-17:00', N'Cajeros, depósitos, retiros, créditos', N'ACTIVA'),

(N'AGE004', N'Agencia EurekaBank Cumbayá', N'Parroquia de Cumbayá', N'Quito', N'Pichincha',
 N'022345681', N'cumbaya@eurekabank.com', -0.201000, -78.432000,
 N'Lunes a viernes 09:00-17:00, sábados 09:00-13:00', N'Cajeros, depósitos, retiros', N'ACTIVA'),

(N'AGE005', N'Agencia EurekaBank Sur', N'Sector Quitumbe, sur de Quito', N'Quito', N'Pichincha',
 N'022345682', N'sur@eurekabank.com', -0.290500, -78.548000,
 N'Lunes a viernes 09:00-17:00', N'Cajeros, depósitos, retiros, créditos, atención al cliente', N'ACTIVA');

-- Casos de prueba del taller:
-- MAP04: agencia INACTIVA -> no debe aparecer en el mapa.
INSERT INTO agencias
(codigo, nombre, direccion, ciudad, provincia, latitud, longitud, estado)
VALUES
(N'AGE900', N'Agencia EurekaBank Cerrada', N'Agencia cerrada temporalmente', N'Quito', N'Pichincha',
 -0.180653, -78.467834, N'INACTIVA');

-- MAP12: coordenadas fuera de rango -> se excluye del resultado.
INSERT INTO agencias
(codigo, nombre, direccion, ciudad, provincia, latitud, longitud, estado)
VALUES
(N'AGE901', N'Agencia con coordenadas erróneas', N'Registro de prueba', N'Quito', N'Pichincha',
 123.4567890, -78.467834, N'ACTIVA');
GO

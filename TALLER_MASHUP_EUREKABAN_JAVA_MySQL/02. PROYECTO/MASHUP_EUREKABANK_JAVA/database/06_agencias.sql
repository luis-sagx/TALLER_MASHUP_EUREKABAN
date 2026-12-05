-- =====================================================================
-- EurekaBank Mashup - Parte 3: Agencias y mejor ruta
-- Ejecutar después de 01_schema.sql.
--
-- Cambio respecto al taller (para que pase hbm2ddl.auto=validate):
--   estado ENUM('ACTIVA','INACTIVA')  ->  VARCHAR(20) + CHECK con los mismos valores.
--   Con ENUM, Hibernate falla: "found [enum (Types#CHAR)], but expecting [varchar]".
--
-- Las agencias son datos ilustrativos, no sucursales reales.
-- =====================================================================

-- Fuerza UTF-8 aunque el cliente use otra codificación (evita "PÃ©rez").
SET NAMES utf8mb4;

USE eurekabank_db;

CREATE TABLE agencias (
    id_agencia BIGINT AUTO_INCREMENT PRIMARY KEY,
    codigo VARCHAR(15) NOT NULL UNIQUE,
    nombre VARCHAR(100) NOT NULL,
    direccion VARCHAR(200) NOT NULL,
    ciudad VARCHAR(80) NOT NULL,
    provincia VARCHAR(80) NOT NULL,
    telefono VARCHAR(20),
    correo VARCHAR(120),
    latitud DECIMAL(10,7) NOT NULL,
    longitud DECIMAL(10,7) NOT NULL,
    horario VARCHAR(150),
    servicios VARCHAR(500),
    estado VARCHAR(20) NOT NULL DEFAULT 'ACTIVA',
    fecha_registro TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_agencia_estado CHECK (estado IN ('ACTIVA', 'INACTIVA')),
    INDEX idx_agencia_estado (estado)
);

-- Agencias del taller (Código 34) y dos más para tener rutas variadas en Quito.
INSERT INTO agencias
(codigo, nombre, direccion, ciudad, provincia, telefono, correo,
 latitud, longitud, horario, servicios, estado)
VALUES
('AGE001', 'Agencia EurekaBank Centro', 'Centro de Quito', 'Quito', 'Pichincha',
 '022345678', 'centro@eurekabank.com', -0.220164, -78.512327,
 'Lunes a viernes 09:00-17:00', 'Cajeros, depósitos, retiros, créditos', 'ACTIVA'),

('AGE002', 'Agencia EurekaBank Norte', 'Sector norte de Quito', 'Quito', 'Pichincha',
 '022345679', 'norte@eurekabank.com', -0.151820, -78.484120,
 'Lunes a viernes 09:00-17:00', 'Cajeros, depósitos, retiros, atención al cliente', 'ACTIVA'),

('AGE003', 'Agencia EurekaBank Valle', 'Sector del Valle de Los Chillos', 'Quito', 'Pichincha',
 '022345680', 'valle@eurekabank.com', -0.292000, -78.459000,
 'Lunes a viernes 09:00-17:00', 'Cajeros, depósitos, retiros, créditos', 'ACTIVA'),

('AGE004', 'Agencia EurekaBank Cumbayá', 'Parroquia de Cumbayá', 'Quito', 'Pichincha',
 '022345681', 'cumbaya@eurekabank.com', -0.201000, -78.432000,
 'Lunes a viernes 09:00-17:00, sábados 09:00-13:00', 'Cajeros, depósitos, retiros', 'ACTIVA'),

('AGE005', 'Agencia EurekaBank Sur', 'Sector Quitumbe, sur de Quito', 'Quito', 'Pichincha',
 '022345682', 'sur@eurekabank.com', -0.290500, -78.548000,
 'Lunes a viernes 09:00-17:00', 'Cajeros, depósitos, retiros, créditos, atención al cliente', 'ACTIVA');

-- Casos de prueba del taller:
-- MAP04: agencia INACTIVA -> no debe aparecer en el mapa.
INSERT INTO agencias
(codigo, nombre, direccion, ciudad, provincia, latitud, longitud, estado)
VALUES
('AGE900', 'Agencia EurekaBank Cerrada', 'Agencia cerrada temporalmente', 'Quito', 'Pichincha',
 -0.180653, -78.467834, 'INACTIVA');

-- MAP12: coordenadas fuera de rango -> se excluye del resultado y se registra en el log.
INSERT INTO agencias
(codigo, nombre, direccion, ciudad, provincia, latitud, longitud, estado)
VALUES
('AGE901', 'Agencia con coordenadas erróneas', 'Registro de prueba', 'Quito', 'Pichincha',
 123.4567890, -78.467834, 'ACTIVA');

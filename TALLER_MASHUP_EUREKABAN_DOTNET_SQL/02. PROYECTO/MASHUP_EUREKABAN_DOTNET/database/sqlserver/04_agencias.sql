-- Agencies and illustrative map data. Run after 01_schema.sql.
USE [eurekabank_db];
GO

IF OBJECT_ID(N'dbo.agencias', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.agencias (
        id_agencia BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT pk_agencias PRIMARY KEY,
        codigo NVARCHAR(15) NOT NULL CONSTRAINT uq_agencias_codigo UNIQUE,
        nombre NVARCHAR(100) NOT NULL,
        direccion NVARCHAR(200) NOT NULL,
        ciudad NVARCHAR(80) NOT NULL,
        provincia NVARCHAR(80) NOT NULL,
        telefono NVARCHAR(20) NULL,
        correo NVARCHAR(120) NULL,
        latitud DECIMAL(10,7) NOT NULL,
        longitud DECIMAL(10,7) NOT NULL,
        horario NVARCHAR(150) NULL,
        servicios NVARCHAR(500) NULL,
        estado NVARCHAR(20) NOT NULL CONSTRAINT df_agencias_estado DEFAULT (N'ACTIVA'),
        fecha_registro DATETIME2(0) NOT NULL CONSTRAINT df_agencias_fecha DEFAULT (SYSDATETIME()),
        CONSTRAINT chk_agencia_estado CHECK (estado IN (N'ACTIVA', N'INACTIVA'))
    );
END;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name=N'idx_agencia_estado' AND object_id=OBJECT_ID(N'dbo.agencias'))
    CREATE INDEX idx_agencia_estado ON dbo.agencias(estado);
GO

IF NOT EXISTS (SELECT 1 FROM dbo.agencias WHERE codigo=N'AGE001')
    INSERT dbo.agencias(codigo,nombre,direccion,ciudad,provincia,telefono,correo,latitud,longitud,horario,servicios,estado)
    VALUES(N'AGE001',N'Agencia EurekaBank Centro',N'Centro de Quito',N'Quito',N'Pichincha',N'022345678',N'centro@eurekabank.com',-0.220164,-78.512327,N'Lunes a viernes 09:00-17:00',N'Cajeros, depósitos, retiros, créditos',N'ACTIVA');
IF NOT EXISTS (SELECT 1 FROM dbo.agencias WHERE codigo=N'AGE002')
    INSERT dbo.agencias(codigo,nombre,direccion,ciudad,provincia,telefono,correo,latitud,longitud,horario,servicios,estado)
    VALUES(N'AGE002',N'Agencia EurekaBank Norte',N'Sector norte de Quito',N'Quito',N'Pichincha',N'022345679',N'norte@eurekabank.com',-0.151820,-78.484120,N'Lunes a viernes 09:00-17:00',N'Cajeros, depósitos, retiros, atención al cliente',N'ACTIVA');
IF NOT EXISTS (SELECT 1 FROM dbo.agencias WHERE codigo=N'AGE003')
    INSERT dbo.agencias(codigo,nombre,direccion,ciudad,provincia,telefono,correo,latitud,longitud,horario,servicios,estado)
    VALUES(N'AGE003',N'Agencia EurekaBank Valle',N'Sector del Valle de Los Chillos',N'Quito',N'Pichincha',N'022345680',N'valle@eurekabank.com',-0.292000,-78.459000,N'Lunes a viernes 09:00-17:00',N'Cajeros, depósitos, retiros, créditos',N'ACTIVA');
IF NOT EXISTS (SELECT 1 FROM dbo.agencias WHERE codigo=N'AGE004')
    INSERT dbo.agencias(codigo,nombre,direccion,ciudad,provincia,telefono,correo,latitud,longitud,horario,servicios,estado)
    VALUES(N'AGE004',N'Agencia EurekaBank Cumbayá',N'Parroquia de Cumbayá',N'Quito',N'Pichincha',N'022345681',N'cumbaya@eurekabank.com',-0.201000,-78.432000,N'Lunes a viernes 09:00-17:00, sábados 09:00-13:00',N'Cajeros, depósitos, retiros',N'ACTIVA');
IF NOT EXISTS (SELECT 1 FROM dbo.agencias WHERE codigo=N'AGE005')
    INSERT dbo.agencias(codigo,nombre,direccion,ciudad,provincia,telefono,correo,latitud,longitud,horario,servicios,estado)
    VALUES(N'AGE005',N'Agencia EurekaBank Sur',N'Sector Quitumbe, sur de Quito',N'Quito',N'Pichincha',N'022345682',N'sur@eurekabank.com',-0.290500,-78.548000,N'Lunes a viernes 09:00-17:00',N'Cajeros, depósitos, retiros, créditos, atención al cliente',N'ACTIVA');
IF NOT EXISTS (SELECT 1 FROM dbo.agencias WHERE codigo=N'AGE900')
    INSERT dbo.agencias(codigo,nombre,direccion,ciudad,provincia,latitud,longitud,estado)
    VALUES(N'AGE900',N'Agencia EurekaBank Cerrada',N'Agencia cerrada temporalmente',N'Quito',N'Pichincha',-0.180653,-78.467834,N'INACTIVA');
IF NOT EXISTS (SELECT 1 FROM dbo.agencias WHERE codigo=N'AGE901')
    INSERT dbo.agencias(codigo,nombre,direccion,ciudad,provincia,latitud,longitud,estado)
    VALUES(N'AGE901',N'Agencia con coordenadas erróneas',N'Registro de prueba',N'Quito',N'Pichincha',123.4567890,-78.467834,N'ACTIVA');
GO

-- EurekaBank schema for Microsoft SQL Server / Amazon RDS for SQL Server.
-- Run against the eurekabank_db database using a database owner/admin account.
USE [eurekabank_db];
GO

CREATE TABLE dbo.clientes (
    id_cliente BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT pk_clientes PRIMARY KEY,
    identificacion NVARCHAR(20) NOT NULL CONSTRAINT uq_clientes_identificacion UNIQUE,
    nombre NVARCHAR(80) NOT NULL,
    apellido NVARCHAR(80) NOT NULL,
    correo NVARCHAR(120) NOT NULL CONSTRAINT uq_clientes_correo UNIQUE,
    telefono NVARCHAR(20) NULL,
    fecha_registro DATETIME2(0) NOT NULL CONSTRAINT df_clientes_fecha DEFAULT (SYSDATETIME())
);
GO

CREATE TABLE dbo.usuarios (
    id_usuario BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT pk_usuarios PRIMARY KEY,
    id_cliente BIGINT NOT NULL CONSTRAINT uq_usuarios_cliente UNIQUE,
    username NVARCHAR(50) NOT NULL CONSTRAINT uq_usuarios_username UNIQUE,
    password_hash NVARCHAR(255) NOT NULL,
    rol NVARCHAR(20) NOT NULL CONSTRAINT df_usuarios_rol DEFAULT (N'CLIENTE'),
    activo BIT NOT NULL CONSTRAINT df_usuarios_activo DEFAULT (1),
    CONSTRAINT fk_usuario_cliente FOREIGN KEY (id_cliente) REFERENCES dbo.clientes(id_cliente)
);
GO

CREATE TABLE dbo.cuentas (
    id_cuenta BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT pk_cuentas PRIMARY KEY,
    id_cliente BIGINT NOT NULL,
    numero_cuenta NVARCHAR(30) NOT NULL CONSTRAINT uq_cuentas_numero UNIQUE,
    tipo NVARCHAR(30) NOT NULL,
    saldo DECIMAL(15,2) NOT NULL CONSTRAINT df_cuentas_saldo DEFAULT (0.00),
    moneda NVARCHAR(3) NOT NULL CONSTRAINT df_cuentas_moneda DEFAULT (N'USD'),
    estado NVARCHAR(20) NOT NULL CONSTRAINT df_cuentas_estado DEFAULT (N'ACTIVA'),
    CONSTRAINT fk_cuenta_cliente FOREIGN KEY (id_cliente) REFERENCES dbo.clientes(id_cliente)
);
GO

CREATE TABLE dbo.movimientos (
    id_movimiento BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT pk_movimientos PRIMARY KEY,
    id_cuenta BIGINT NOT NULL,
    tipo NVARCHAR(20) NOT NULL,
    valor DECIMAL(15,2) NOT NULL,
    fecha DATETIME2(0) NOT NULL CONSTRAINT df_movimientos_fecha DEFAULT (SYSDATETIME()),
    descripcion NVARCHAR(255) NULL,
    saldo_resultante DECIMAL(15,2) NOT NULL,
    CONSTRAINT fk_movimiento_cuenta FOREIGN KEY (id_cuenta) REFERENCES dbo.cuentas(id_cuenta)
);
GO

CREATE TABLE dbo.establecimientos (
    id_establecimiento BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT pk_establecimientos PRIMARY KEY,
    nombre NVARCHAR(120) NOT NULL,
    ruc NVARCHAR(20) NOT NULL CONSTRAINT uq_establecimientos_ruc UNIQUE,
    direccion NVARCHAR(200) NULL,
    telefono NVARCHAR(20) NULL,
    correo NVARCHAR(120) NULL,
    id_cuenta_receptora BIGINT NOT NULL CONSTRAINT uq_establecimientos_cuenta UNIQUE,
    estado NVARCHAR(20) NOT NULL CONSTRAINT df_establecimientos_estado DEFAULT (N'ACTIVO'),
    fecha_registro DATETIME2(0) NOT NULL CONSTRAINT df_establecimientos_fecha DEFAULT (SYSDATETIME()),
    CONSTRAINT fk_establecimiento_cuenta FOREIGN KEY (id_cuenta_receptora) REFERENCES dbo.cuentas(id_cuenta)
);
GO

CREATE TABLE dbo.codigos_qr (
    id_qr BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT pk_codigos_qr PRIMARY KEY,
    id_establecimiento BIGINT NOT NULL,
    token NVARCHAR(36) NOT NULL CONSTRAINT uq_codigos_qr_token UNIQUE,
    estado NVARCHAR(20) NOT NULL CONSTRAINT df_codigos_qr_estado DEFAULT (N'ACTIVO'),
    fecha_creacion DATETIME2(0) NOT NULL CONSTRAINT df_codigos_qr_fecha DEFAULT (SYSDATETIME()),
    fecha_expiracion DATETIME2(0) NULL,
    CONSTRAINT fk_qr_establecimiento FOREIGN KEY (id_establecimiento) REFERENCES dbo.establecimientos(id_establecimiento)
);
GO

CREATE TABLE dbo.pagos (
    id_pago BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT pk_pagos PRIMARY KEY,
    referencia NVARCHAR(50) NOT NULL CONSTRAINT uq_pagos_referencia UNIQUE,
    id_cliente BIGINT NOT NULL,
    id_cuenta_origen BIGINT NOT NULL,
    id_establecimiento BIGINT NOT NULL,
    id_qr BIGINT NOT NULL,
    importe DECIMAL(15,2) NOT NULL,
    moneda NVARCHAR(3) NOT NULL CONSTRAINT df_pagos_moneda DEFAULT (N'USD'),
    estado NVARCHAR(20) NOT NULL CONSTRAINT df_pagos_estado DEFAULT (N'PENDIENTE'),
    clave_idempotencia NVARCHAR(64) NOT NULL CONSTRAINT uq_pagos_idempotencia UNIQUE,
    fecha_pago DATETIME2(0) NULL,
    fecha_creacion DATETIME2(0) NOT NULL CONSTRAINT df_pagos_fecha DEFAULT (SYSDATETIME()),
    CONSTRAINT fk_pago_cliente FOREIGN KEY (id_cliente) REFERENCES dbo.clientes(id_cliente),
    CONSTRAINT fk_pago_cuenta FOREIGN KEY (id_cuenta_origen) REFERENCES dbo.cuentas(id_cuenta),
    CONSTRAINT fk_pago_establecimiento FOREIGN KEY (id_establecimiento) REFERENCES dbo.establecimientos(id_establecimiento),
    CONSTRAINT fk_pago_qr FOREIGN KEY (id_qr) REFERENCES dbo.codigos_qr(id_qr),
    CONSTRAINT chk_pago_importe CHECK (importe > 0)
);
GO

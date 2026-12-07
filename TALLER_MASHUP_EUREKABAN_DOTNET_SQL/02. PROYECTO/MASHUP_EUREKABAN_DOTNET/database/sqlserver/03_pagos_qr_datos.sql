-- Demo merchant and QR tokens. Run after 01_schema.sql and 02_datos_prueba.sql.
USE [eurekabank_db];
GO

IF NOT EXISTS (SELECT 1 FROM dbo.clientes WHERE identificacion=N'1799999999001')
    INSERT dbo.clientes(identificacion,nombre,apellido,correo,telefono)
    VALUES(N'1799999999001',N'Supermercado',N'Los Andes',N'pagos@losandes.example',N'022345678');
IF NOT EXISTS (SELECT 1 FROM dbo.cuentas WHERE numero_cuenta=N'99000012345')
    INSERT dbo.cuentas(id_cliente,numero_cuenta,tipo,saldo,moneda,estado)
    SELECT id_cliente,N'99000012345',N'COMERCIAL',1000.00,N'USD',N'ACTIVA' FROM dbo.clientes WHERE identificacion=N'1799999999001';
IF NOT EXISTS (SELECT 1 FROM dbo.establecimientos WHERE ruc=N'1799999999001')
    INSERT dbo.establecimientos(nombre,ruc,direccion,telefono,correo,id_cuenta_receptora)
    SELECT N'Supermercado Los Andes',N'1799999999001',N'Av. Principal y Calle Central',N'022345678',N'pagos@losandes.example',id_cuenta
    FROM dbo.cuentas WHERE numero_cuenta=N'99000012345';
GO

IF NOT EXISTS (SELECT 1 FROM dbo.codigos_qr WHERE token=N'3f1c9a2e-5b7d-4e8a-9c6f-1a2b3c4d5e6f')
    INSERT dbo.codigos_qr(id_establecimiento,token,estado,fecha_expiracion)
    SELECT id_establecimiento,N'3f1c9a2e-5b7d-4e8a-9c6f-1a2b3c4d5e6f',N'ACTIVO',NULL FROM dbo.establecimientos WHERE ruc=N'1799999999001';
IF NOT EXISTS (SELECT 1 FROM dbo.codigos_qr WHERE token=N'00000000-0000-4000-8000-000000000001')
    INSERT dbo.codigos_qr(id_establecimiento,token,estado,fecha_expiracion)
    SELECT id_establecimiento,N'00000000-0000-4000-8000-000000000001',N'INACTIVO',NULL FROM dbo.establecimientos WHERE ruc=N'1799999999001';
IF NOT EXISTS (SELECT 1 FROM dbo.codigos_qr WHERE token=N'00000000-0000-4000-8000-000000000002')
    INSERT dbo.codigos_qr(id_establecimiento,token,estado,fecha_expiracion)
    SELECT id_establecimiento,N'00000000-0000-4000-8000-000000000002',N'ACTIVO',CONVERT(DATETIME2(0),N'2025-01-01 00:00:00',120)
    FROM dbo.establecimientos WHERE ruc=N'1799999999001';
GO

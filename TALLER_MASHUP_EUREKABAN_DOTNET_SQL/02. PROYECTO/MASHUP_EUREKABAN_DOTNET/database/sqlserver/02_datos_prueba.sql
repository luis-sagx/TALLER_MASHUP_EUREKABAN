-- Idempotent demo data for SQL Server.
USE [eurekabank_db];
GO

IF NOT EXISTS (SELECT 1 FROM dbo.clientes WHERE identificacion=N'1712345678')
    INSERT dbo.clientes(identificacion,nombre,apellido,correo,telefono) VALUES(N'1712345678',N'Juan',N'Pérez',N'juan@gmail.com',N'0991234567');
IF NOT EXISTS (SELECT 1 FROM dbo.clientes WHERE identificacion=N'1723456789')
    INSERT dbo.clientes(identificacion,nombre,apellido,correo,telefono) VALUES(N'1723456789',N'María',N'López',N'maria@gmail.com',N'0987654321');
IF NOT EXISTS (SELECT 1 FROM dbo.clientes WHERE identificacion=N'1700000001')
    INSERT dbo.clientes(identificacion,nombre,apellido,correo,telefono) VALUES(N'1700000001',N'Administrador',N'EurekaBank',N'admin@eurekabank.com',N'022000000');
GO

IF NOT EXISTS (SELECT 1 FROM dbo.usuarios WHERE username=N'jperez')
    INSERT dbo.usuarios(id_cliente,username,password_hash,rol)
    SELECT id_cliente,N'jperez',N'$2a$12$t06o5VFGq.s3bXURDtfU9eoRn1HnKw1dqXWA0J232dirYVoe6UMg2',N'CLIENTE' FROM dbo.clientes WHERE identificacion=N'1712345678';
IF NOT EXISTS (SELECT 1 FROM dbo.usuarios WHERE username=N'mlopez')
    INSERT dbo.usuarios(id_cliente,username,password_hash,rol)
    SELECT id_cliente,N'mlopez',N'$2a$12$t06o5VFGq.s3bXURDtfU9eoRn1HnKw1dqXWA0J232dirYVoe6UMg2',N'CLIENTE' FROM dbo.clientes WHERE identificacion=N'1723456789';
IF NOT EXISTS (SELECT 1 FROM dbo.usuarios WHERE username=N'admin')
    INSERT dbo.usuarios(id_cliente,username,password_hash,rol)
    SELECT id_cliente,N'admin',N'$2a$12$cGAYl2u828P18FmButuoJ.66YsY0g06xi24LPTH7kElRxWrVUNwYO',N'ADMIN' FROM dbo.clientes WHERE identificacion=N'1700000001';
GO

IF NOT EXISTS (SELECT 1 FROM dbo.cuentas WHERE numero_cuenta=N'22000012345')
    INSERT dbo.cuentas(id_cliente,numero_cuenta,tipo,saldo,moneda)
    SELECT id_cliente,N'22000012345',N'AHORROS',2500.00,N'USD' FROM dbo.clientes WHERE identificacion=N'1712345678';
IF NOT EXISTS (SELECT 1 FROM dbo.cuentas WHERE numero_cuenta=N'22000012346')
    INSERT dbo.cuentas(id_cliente,numero_cuenta,tipo,saldo,moneda)
    SELECT id_cliente,N'22000012346',N'CORRIENTE',1200.00,N'USD' FROM dbo.clientes WHERE identificacion=N'1712345678';
IF NOT EXISTS (SELECT 1 FROM dbo.cuentas WHERE numero_cuenta=N'22000067890')
    INSERT dbo.cuentas(id_cliente,numero_cuenta,tipo,saldo,moneda)
    SELECT id_cliente,N'22000067890',N'AHORROS',800.00,N'USD' FROM dbo.clientes WHERE identificacion=N'1723456789';
IF NOT EXISTS (SELECT 1 FROM dbo.cuentas WHERE numero_cuenta=N'22000099999')
    INSERT dbo.cuentas(id_cliente,numero_cuenta,tipo,saldo,moneda)
    SELECT id_cliente,N'22000099999',N'AHORROS',2500.00,N'USD' FROM dbo.clientes WHERE identificacion=N'1700000001';
GO

IF NOT EXISTS (SELECT 1 FROM dbo.movimientos m JOIN dbo.cuentas c ON c.id_cuenta=m.id_cuenta WHERE c.numero_cuenta=N'22000012345')
    INSERT dbo.movimientos(id_cuenta,tipo,valor,descripcion,saldo_resultante)
    SELECT id_cuenta,N'DEPOSITO',2500.00,N'Depósito inicial de prueba',2500.00 FROM dbo.cuentas WHERE numero_cuenta=N'22000012345';
IF NOT EXISTS (SELECT 1 FROM dbo.movimientos m JOIN dbo.cuentas c ON c.id_cuenta=m.id_cuenta WHERE c.numero_cuenta=N'22000012346')
    INSERT dbo.movimientos(id_cuenta,tipo,valor,descripcion,saldo_resultante)
    SELECT id_cuenta,N'DEPOSITO',1500.00,N'Depósito inicial de prueba',1500.00 FROM dbo.cuentas WHERE numero_cuenta=N'22000012346';
IF NOT EXISTS (SELECT 1 FROM dbo.movimientos m JOIN dbo.cuentas c ON c.id_cuenta=m.id_cuenta WHERE c.numero_cuenta=N'22000012346' AND m.tipo=N'RETIRO')
    INSERT dbo.movimientos(id_cuenta,tipo,valor,descripcion,saldo_resultante)
    SELECT id_cuenta,N'RETIRO',300.00,N'Retiro en cajero',1200.00 FROM dbo.cuentas WHERE numero_cuenta=N'22000012346';
IF NOT EXISTS (SELECT 1 FROM dbo.movimientos m JOIN dbo.cuentas c ON c.id_cuenta=m.id_cuenta WHERE c.numero_cuenta=N'22000067890')
    INSERT dbo.movimientos(id_cuenta,tipo,valor,descripcion,saldo_resultante)
    SELECT id_cuenta,N'DEPOSITO',800.00,N'Depósito inicial de prueba',800.00 FROM dbo.cuentas WHERE numero_cuenta=N'22000067890';
IF NOT EXISTS (SELECT 1 FROM dbo.movimientos m JOIN dbo.cuentas c ON c.id_cuenta=m.id_cuenta WHERE c.numero_cuenta=N'22000099999')
    INSERT dbo.movimientos(id_cuenta,tipo,valor,descripcion,saldo_resultante)
    SELECT id_cuenta,N'DEPOSITO',2500.00,N'Depósito inicial de prueba',2500.00 FROM dbo.cuentas WHERE numero_cuenta=N'22000099999';
GO

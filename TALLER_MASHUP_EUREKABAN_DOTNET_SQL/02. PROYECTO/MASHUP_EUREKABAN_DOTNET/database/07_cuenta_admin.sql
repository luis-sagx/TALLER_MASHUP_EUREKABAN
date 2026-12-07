-- =====================================================================
-- EurekaBank Mashup - Cuenta bancaria de demostración para ADMIN (SQL Server)
-- Ejecutar una vez en eurekabank_db después de 02_datos_prueba.sql.
-- Puede volver a ejecutarse: no duplica la cuenta ni su movimiento inicial.
-- =====================================================================

USE eurekabank_db;
GO

-- Crea una cuenta de prueba para el usuario admin solo si aún no tiene cuentas.
INSERT INTO cuentas (id_cliente, numero_cuenta, tipo, saldo, moneda, estado)
SELECT u.id_cliente, N'22000099999', N'AHORROS', 2500.00, N'USD', N'ACTIVA'
FROM usuarios u
WHERE u.username = N'admin'
  AND u.rol = N'ADMIN'
  AND NOT EXISTS (
      SELECT 1 FROM cuentas c WHERE c.id_cliente = u.id_cliente
  )
  AND NOT EXISTS (
      SELECT 1 FROM cuentas c WHERE c.numero_cuenta = N'22000099999'
  );

-- Registra el saldo inicial únicamente si esa cuenta todavía no tiene movimientos.
INSERT INTO movimientos (id_cuenta, tipo, valor, descripcion, saldo_resultante)
SELECT c.id_cuenta, N'DEPOSITO', c.saldo, N'Depósito inicial de prueba', c.saldo
FROM cuentas c
JOIN usuarios u ON u.id_cliente = c.id_cliente
WHERE u.username = N'admin'
  AND u.rol = N'ADMIN'
  AND c.numero_cuenta = N'22000099999'
  AND NOT EXISTS (
      SELECT 1 FROM movimientos m WHERE m.id_cuenta = c.id_cuenta
  );

-- Confirma la cuenta del administrador.
SELECT c.numero_cuenta, c.tipo, c.saldo, c.moneda, c.estado
FROM cuentas c
JOIN usuarios u ON u.id_cliente = c.id_cliente
WHERE u.username = N'admin';
GO

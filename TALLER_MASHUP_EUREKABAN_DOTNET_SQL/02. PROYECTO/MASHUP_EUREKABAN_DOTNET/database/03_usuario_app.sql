-- =====================================================================
-- Usuario de la aplicación con permisos limitados (recomendación del taller:
-- no usar el usuario maestro admin desde el código).
-- Cambie la contraseña antes de ejecutar y NO la suba al repositorio.
-- SQL Server exige una clave compleja (mayúsculas, minúsculas, números, símbolos).
-- Después, en .env: EUREKA_DB_USER=eureka_app y EUREKA_DB_PASSWORD=<esa clave>.
-- =====================================================================

USE master;
GO

IF NOT EXISTS (SELECT 1 FROM sys.server_principals WHERE name = N'eureka_app')
    CREATE LOGIN eureka_app WITH PASSWORD = N'CAMBIAR_esta_Clave_2026!',
        DEFAULT_DATABASE = eurekabank_db, CHECK_POLICY = ON;
GO

USE eurekabank_db;
GO

IF NOT EXISTS (SELECT 1 FROM sys.database_principals WHERE name = N'eureka_app')
    CREATE USER eureka_app FOR LOGIN eureka_app;
GO

GRANT SELECT, INSERT, UPDATE, DELETE ON SCHEMA::dbo TO eureka_app;
GO

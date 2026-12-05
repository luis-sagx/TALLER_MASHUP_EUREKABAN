-- =====================================================================
-- Usuario de la aplicación con permisos limitados (recomendación del taller:
-- no usar admin_eureka desde el código Java).
-- Cambie la contraseña antes de ejecutar y NO la suba al repositorio.
-- =====================================================================

-- Fuerza UTF-8 aunque el cliente use otra codificación (evita "PÃ©rez").
SET NAMES utf8mb4;

CREATE USER IF NOT EXISTS 'eureka_app'@'%' IDENTIFIED BY 'CAMBIAR_ESTA_CLAVE';

GRANT SELECT, INSERT, UPDATE, DELETE
ON eurekabank_db.* TO 'eureka_app'@'%';

FLUSH PRIVILEGES;

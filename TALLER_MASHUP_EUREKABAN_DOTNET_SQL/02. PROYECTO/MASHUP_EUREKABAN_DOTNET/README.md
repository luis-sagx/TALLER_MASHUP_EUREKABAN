# EurekaBank en .NET + SQL Server

Versión ASP.NET Core MVC del proyecto Java EurekaBank. Mantiene las rutas, reglas de negocio, tablas y recursos visuales; usa Microsoft.Data.SqlClient para Amazon RDS for SQL Server.

## Configurar la conexión

El archivo `.env` va en la carpeta del proyecto (`MASHUP_EUREKABAN_DOTNET`) y puede usar estas variables:

```dotenv
EUREKA_DB_HOST=sqlserver.xxxxxxxxxxxxx.us-east-2.rds.amazonaws.com
EUREKA_DB_PORT=1433
EUREKA_DB_NAME=eurekabank_db
EUREKA_DB_USER=eureka_app
EUREKA_DB_PASSWORD=TU_CLAVE
```

El proyecto ya carga ese `.env`. La conexión se cifra con `Encrypt=True` y valida el certificado del servidor (`TrustServerCertificate=False`). También acepta `ConnectionStrings:EurekaBank` por User Secrets, con este formato:

```text
Server=HOST,1433;Initial Catalog=eurekabank_db;User ID=eureka_app;Password=TU_CLAVE;Encrypt=True;TrustServerCertificate=False;
```

No pongas comillas alrededor del host ni agregues `jdbc:mysql://`. El puerto SQL Server es `1433`. El `.env` está ignorado por Git; no subas la contraseña.

## Preparar la base SQL Server

La base debe llamarse `eurekabank_db`. Si el esquema aún no existe, ejecutar en SSMS/Azure Data Studio los scripts de `database/sqlserver/` en este orden:

1. `01_schema.sql`
2. `02_datos_prueba.sql`
3. `03_pagos_qr_datos.sql`
4. `04_agencias.sql`

Los scripts `database/*.sql` de la carpeta superior son la versión antigua para MySQL; no los ejecutes en SQL Server. Los scripts de `database/sqlserver/` crean las tablas equivalentes y datos de demostración. Necesitarás permisos de creación de tablas para inicializar la base. Si `eureka_app` solo tiene permisos de uso, pide al administrador de SQL Server que ejecute esos scripts y luego usa `eureka_app` para la aplicación.

## Ejecutar

Abre `MashupDotnet.slnx`, selecciona el proyecto como inicio y pulsa **F5**. Requiere acceso al endpoint RDS por TCP/1433 y acceso a Frankfurter, OSRM, Leaflet y al lector QR para los mashups externos. La cámara requiere `localhost` o HTTPS.

## Funcionalidades

- Inicio de sesión BCrypt y roles CLIENTE/ADMIN.
- Dashboard, cuentas, depósitos/retiros simulados y movimientos.
- Conversión informativa con Frankfurter.
- Escaneo/ingreso de token QR, autorización de pago atómica e idempotente, historial y comprobante imprimible.
- Panel admin de códigos QR, pagos recibidos e imágenes PNG.
- Agencias, endpoint público `/api/agencias`, geolocalización y rutas OSRM.

Las rutas conservan las URLs del proyecto Java. Los archivos `estilos.css`, `pagos-qr.css`, `mapa.css` y `mapa.js` se mantienen iguales a los originales.

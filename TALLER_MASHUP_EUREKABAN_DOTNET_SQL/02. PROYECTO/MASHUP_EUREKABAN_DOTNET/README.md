# EurekaBank en .NET

Versión ASP.NET Core MVC del proyecto Java EurekaBank, migrada a **SQL Server (Amazon RDS for SQL Server)**. Los repositorios usan Entity Framework Core con el proveedor oficial de SQL Server; se conservan las rutas, reglas y recursos visuales.

## Configurar SQL Server

### URL pública para pagos QR

Agrega la URL base pública de tu túnel al `.env` (sin una ruta final):

```env
EUREKA_PUBLIC_BASE_URL=https://tu-subdominio.ngrok-free.app
```

La imagen QR codifica la URL completa `/pago/qr?token=...`. Si cambia la dirección del túnel, actualiza esta variable y reinicia la aplicación; los QR se generan nuevamente al solicitar su imagen. Al escanearlo sin sesión, el inicio de sesión devuelve al pago QR.

### 1. Credenciales (`.env`)

Crear un archivo `.env` junto a `MashupDotnet.csproj` (ya está en `.gitignore`, no se sube al repositorio):

```env
EUREKA_DB_HOST=tu-instancia.xxxxxx.us-east-2.rds.amazonaws.com
EUREKA_DB_PORT=1433
EUREKA_DB_NAME=eurekabank_db
EUREKA_DB_USER=admin
EUREKA_DB_PASSWORD=tu_clave
```

El `.env` tiene prioridad sobre las variables de entorno de Windows (las `EUREKA_DB_*` del proyecto Java apuntan a MySQL); si no hay `.env`, se usan las variables del sistema. Como alternativa se puede definir la cadena completa `ConnectionStrings:EurekaBank` en *User Secrets* (clic derecho al proyecto → **Administrar secretos de usuario**):

```json
{
  "ConnectionStrings": {
    "EurekaBank": "Server=HOST,1433;Database=eurekabank_db;User ID=eureka_app;Password=CLAVE;Encrypt=True;TrustServerCertificate=False;"
  }
}
```

La conexión va cifrada con TLS y valida el certificado del servidor (`TrustServerCertificate=False`). En Windows, importar el bundle oficial de Amazon RDS de la región de la instancia al almacén **Entidades de certificación raíz de confianza**.

El acceso a datos usa `BankDbContext` y entidades EF Core que se mapean al esquema SQL Server existente. No se ejecutan migraciones automáticas ni se modifica el esquema de RDS al iniciar la aplicación.

### 2. Red en AWS

En la instancia RDS: **Public access = Yes** y, en su **Security Group**, una regla de entrada *MSSQL (TCP 1433)* desde tu IP (`Mi IP`).

### 3. Crear la base de datos

La aplicación no crea ni modifica el esquema. Los scripts T-SQL de `database/` se ejecutan en este orden: `01_schema`, `02_datos_prueba`, (`03_usuario_app`, opcional), `04_pagos_qr`, `05_datos_qr`, `06_agencias`, `07_cuenta_admin`.

La secuencia completa de `database/` incluye la creación del usuario de aplicación y un script de ejecución que lee el `.env`:

```powershell
powershell -ExecutionPolicy Bypass -File database\ejecutar_scripts.ps1          # prueba la conexión
powershell -ExecutionPolicy Bypass -File database\ejecutar_scripts.ps1 -Crear   # crea BD, tablas y datos
```

`-Crear` necesita el usuario maestro (`admin`) en el `.env`: `eureka_app` solo tiene permisos de lectura/escritura de datos. Después de crear la base y ejecutar `03_usuario_app.sql` (con una clave propia que no se sube al repositorio), poner `eureka_app` en el `.env`.

O abriéndolos en SSMS / Azure Data Studio y ejecutándolos en orden (están en UTF-8 con BOM para conservar las tildes).

La carpeta `database/sqlserver/` contiene una secuencia simplificada de cuatro scripts usada en esta guía. Ejecuta una sola de las dos secuencias en una base nueva; ambas crean las mismas tablas principales.

Usuarios de prueba: `jperez` / `Eureka123*`, `mlopez` / `Eureka123*`, `admin` / `Admin123*`.

Diferencias principales respecto a MySQL: `IDENTITY` en lugar de `AUTO_INCREMENT`, `BIT` en lugar de `BOOLEAN`, `DATETIME2` en lugar de `TIMESTAMP`, `NVARCHAR` para texto, `TOP (1)` en lugar de `LIMIT 1` y `WITH (UPDLOCK, ROWLOCK)` en lugar de `FOR UPDATE`.

## Ejecutar

Seleccionar `MashupDotnet` como proyecto de inicio y usar **F5**. Requiere acceso de red a SQL Server y a Frankfurter, OSRM y Leaflet/QR scanner para sus mashups externos. La cámara del lector QR requiere `localhost` o HTTPS.

## Funcionalidades migradas

- Inicio y cierre de sesión con los hashes BCrypt y roles actuales.
- Dashboard y consultas de cuentas y movimientos.
- Depósitos y retiros simulados con registro transaccional de movimientos.
- Conversión informativa de saldos con Frankfurter.
- Escaneo manual o con cámara, confirmación, pago QR transaccional/idempotente, comprobante imprimible e historial.
- Panel admin de QR y pagos recibidos; imágenes QR PNG.
- Mapa de agencias y endpoint público `/api/agencias`, geolocalización, selección por cercanía y rutas alternativas OSRM.

Las rutas conservan las URLs del proyecto Java. Los CSS `estilos.css`, `pagos-qr.css`, `mapa.css` y `mapa.js` se mantienen idénticos a los originales.

## API REST para el cliente móvil

La app móvil `../CLIMOV_EUREKABANK_DOTNET` consume JSON en `http://localhost:5288/api/movil` (`Controllers/MovilApiController.cs` (perfil de ejecución `movil`: `dotnet run --launch-profile movil`)). Usa la misma sesión (cookie) y las mismas reglas de negocio que la web. Toda petición debe llevar la cabecera `X-EurekaBank-Client: movil`, que además protege contra CSRF.

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/login` | `{username, password}` → `{nombre, username, rol}` |
| POST | `/logout` | Cierra la sesión |
| GET | `/cuentas` | Cuentas del cliente |
| GET | `/movimientos` | Movimientos del cliente |
| POST | `/operacion` | `{cuentaId, tipo: DEPOSITO\|RETIRO, monto}` |
| GET | `/monedas` | Monedas de conversión |
| GET | `/conversion?cuentaId=&moneda=` | Saldo convertido con Frankfurter |
| GET | `/qr?contenido=` | Valida el texto del QR y emite la clave de idempotencia |
| POST | `/pagos` | `{token, cuentaId, importe, claveIdempotencia}` → comprobante |
| GET | `/pagos` | Historial (cliente) o pagos recibidos (admin) |
| GET | `/qr/codigos` | (admin) QR vigentes de los comercios con su imagen PNG en Base64 |

Errores: `{"error": "mensaje"}` con 400 (datos), 401 (sin sesión), 403 (cuenta ajena), 404 (QR no vigente), 409 (pago ya procesado) o 502 (Frankfurter caído). Las agencias siguen en `GET /api/agencias` (público).

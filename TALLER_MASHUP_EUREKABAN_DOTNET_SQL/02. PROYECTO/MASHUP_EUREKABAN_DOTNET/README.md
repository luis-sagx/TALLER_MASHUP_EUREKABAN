# EurekaBank en .NET

Versión ASP.NET Core MVC del proyecto Java EurekaBank. Conserva las tablas MySQL y reutiliza los estilos y scripts web originales.

## Configurar MySQL

La aplicación no crea ni modifica el esquema. Si la base todavía no existe, ejecutar en MySQL los scripts copiados a `database/` en el mismo orden documentado en `EUREKABANK/README.md`.

En Visual Studio, configurar el secreto `ConnectionStrings:EurekaBank` (clic derecho al proyecto → **Administrar secretos de usuario**) con:

```json
{
  "ConnectionStrings": {
    "EurekaBank": "Server=HOST;Port=3306;Database=eurekabank_db;User ID=eureka_app;Password=CLAVE;SslMode=Preferred;"
  }
}
```

También carga un `.env` en la carpeta `MashupDotnet` (o el `.env` hermano de `EUREKABANK`) y acepta las variables de proceso existentes del proyecto Java: `EUREKA_DB_URL` (`jdbc:mysql://HOST:3306/eurekabank_db?...`), `EUREKA_DB_USER` y `EUREKA_DB_PASSWORD`. Las variables del sistema tienen prioridad sobre `.env`. No copiar credenciales al repositorio.

## Ejecutar

Seleccionar `MashupDotnet` como proyecto de inicio y usar **F5**. Requiere acceso de red a MySQL y a Frankfurter, OSRM y Leaflet/QR scanner para sus mashups externos. La cámara del lector QR requiere `localhost` o HTTPS.

## Funcionalidades migradas

- Inicio y cierre de sesión con los hashes BCrypt y roles actuales.
- Dashboard y consultas de cuentas y movimientos.
- Depósitos y retiros simulados con registro transaccional de movimientos.
- Conversión informativa de saldos con Frankfurter.
- Escaneo manual o con cámara, confirmación, pago QR transaccional/idempotente, comprobante imprimible e historial.
- Panel admin de QR y pagos recibidos; imágenes QR PNG.
- Mapa de agencias y endpoint público `/api/agencias`, geolocalización, selección por cercanía y rutas alternativas OSRM.

Las rutas conservan las URLs del proyecto Java. Los CSS `estilos.css`, `pagos-qr.css`, `mapa.css` y `mapa.js` se mantienen idénticos a los originales.

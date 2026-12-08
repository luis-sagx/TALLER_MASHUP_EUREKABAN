# CLIMOV EurekaBank — Java + MySQL

Cliente móvil Android (Kotlin + Jetpack Compose) del Mashup EurekaBank. Consume la API REST `/api/movil` del servidor `MASHUP_EUREKABANK_JAVA` (Payara + MySQL en AWS RDS).

## Funcionalidades

| Pantalla | Qué hace | Servicio |
|---|---|---|
| Login | Inicia sesión con los usuarios de la web (BCrypt). | `POST /api/movil/login` |
| Cuentas | Saldos, depósitos y retiros simulados. | `GET /cuentas`, `POST /operacion` |
| Movimientos | Historial de transacciones. | `GET /movimientos` |
| Conversión | Saldo de una cuenta en otra moneda. | `GET /conversion` → **Frankfurter** |
| Pagar con QR | Escanea el QR con la cámara (ZXing) o escribe el token; valida, elige la cuenta y paga. | `GET /qr`, `POST /pagos` |
| Mis pagos / Pagos recibidos | Comprobantes del cliente; el admin ve los pagos recibidos de todos. | `GET /pagos` |
| Inicio (admin) | Muestra los códigos QR de los comercios, como el panel web, para que otro celular los escanee y pague. | `GET /qr/codigos` |
| Agencias | Mapa con la ubicación del teléfono, agencias ordenadas por distancia y la mejor ruta. | `/api/agencias` + **Leaflet/OpenStreetMap** + **OSRM** |

El QR se acepta en cualquiera de sus formatos: `EUREKABANK|PAY|<token>`, el enlace público `.../pago/qr?token=<token>` o el token solo.

## Ejecutar

1. Levantar el servidor Java en Payara (ver `../MASHUP_EUREKABANK_JAVA/README.md`). Debe responder en `http://localhost:8080/EurekaBankMashup/`.
2. Abrir esta carpeta en **Android Studio** y ejecutar en un emulador (`10.0.2.2` es el PC visto desde el emulador).
   Por consola: `gradlew assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`.
3. Para un **celular real** en la misma red Wi-Fi, compilar con la IP del PC:

   ```
   gradlew assembleDebug -PapiUrl=http://192.168.1.50:8080/EurekaBankMashup/
   ```

   y permitir el puerto 8080 en el Firewall de Windows.

### Probar desde otra red (ngrok)

Para que alguien fuera de tu Wi-Fi use la app, publica Payara con el dominio fijo de tu cuenta ngrok (se ve en dashboard.ngrok.com → Domains):

```
ngrok http --url=TU-DOMINIO.ngrok-free.dev 8080
gradlew assembleDebug -PapiUrl=https://TU-DOMINIO.ngrok-free.dev/EurekaBankMashup/
```

La app envía la cabecera `ngrok-skip-browser-warning`, así que la página de aviso de ngrok gratuito no interfiere (tampoco en el mapa). Payara y ngrok deben quedar corriendo mientras la otra persona prueba.

Usuarios de prueba: `jperez` / `Eureka123*`, `mlopez` / `Eureka123*`, `admin` / `Admin123*`.
QR de prueba: `3f1c9a2e-5b7d-4e8a-9c6f-1a2b3c4d5e6f` (activo), `...000000000001` (inactivo), `...000000000002` (expirado).

> En el emulador la ubicación por defecto es California: si el teléfono está a más de 150 km de las agencias, el mapa usa el centro de Quito. Se puede fijar una ubicación de Quito en *Extended controls → Location* o tocar el mapa para cambiar el origen.

## Estructura

```
app/src/main/
├── assets/mapa_agencias.html     Mapa (Leaflet + OSM + OSRM), compartido con el CLIMOV .NET
└── java/ec/edu/monster/climov/
    ├── MainActivity.kt           Navegación (Navigation Compose)
    ├── data/EurekaApi.kt         Cliente HTTP (OkHttp + Gson), cookie de sesión y cabecera X-EurekaBank-Client
    ├── data/Modelos.kt           Modelos de la API
    └── ui/                       Tema, componentes y pantallas
```

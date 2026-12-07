# CLIMOV EurekaBank — .NET + SQL Server

Cliente móvil Android (.NET MAUI, páginas en C#) del Mashup EurekaBank. Consume la API REST `/api/movil` del servidor `MASHUP_EUREKABAN_DOTNET` (ASP.NET Core + SQL Server en AWS RDS).

## Funcionalidades

| Página | Qué hace | Servicio |
|---|---|---|
| Login | Inicia sesión con los usuarios de la web (BCrypt). | `POST /api/movil/login` |
| Cuentas | Saldos, depósitos y retiros simulados. | `GET /cuentas`, `POST /operacion` |
| Movimientos | Historial de transacciones. | `GET /movimientos` |
| Conversión | Saldo de una cuenta en otra moneda. | `GET /conversion` → **Frankfurter** |
| Pagar con QR | Toma la foto del QR con la app de cámara del teléfono o elige una imagen (se lee con ZXing.Net), o escribe el token; valida, elige la cuenta y paga. | `GET /qr`, `POST /pagos` |
| Mis pagos / Pagos recibidos | Comprobantes del cliente; el admin ve los pagos recibidos de todos. | `GET /pagos` |
| Inicio (admin) | Muestra los códigos QR de los comercios, como el panel web, para que otro celular los escanee y pague. | `GET /qr/codigos` |
| Agencias | Mapa con la ubicación del teléfono, agencias ordenadas por distancia y la mejor ruta. | `/api/agencias` + **Leaflet/OpenStreetMap** + **OSRM** |

El QR se acepta en cualquiera de sus formatos: `EUREKABANK|PAY|<token>`, el enlace público `.../pago/qr?token=<token>` o el token solo.

## Ejecutar

1. Levantar el servidor con el perfil **movil** (escucha en `http://0.0.0.0:5288`, sin redirección a HTTPS para `/api`):

   ```
   cd ../MASHUP_EUREKABAN_DOTNET
   dotnet run --launch-profile movil
   ```

2. Abrir `CLIMOV_EUREKABANK_DOTNET.csproj` en **Visual Studio 2026** y ejecutar en un emulador Android (`10.0.2.2:5288` es el PC visto desde el emulador).
   Para generar un **APK instalable** (copiarlo al celular e instalarlo) hay que usar **Release**: el APK de Debug no incluye el código de la app (Visual Studio lo despliega aparte) y se cierra al abrirlo.

   ```
   dotnet publish -f net10.0-android -c Release -p:AndroidSdkDirectory=%LOCALAPPDATA%\Android\Sdk -o publicado
   ```

   APK: `publicado/ec.edu.monster.climov.eurekabank.dotnet-Signed.apk` (sirve para emulador y celular).
3. Para un **celular real** en la misma red Wi-Fi, agregar la IP del PC: `-p:ServerUrl=http://192.168.1.50:5288`, y permitir el puerto 5288 en el Firewall de Windows.

Usuarios de prueba: `jperez` / `Eureka123*`, `mlopez` / `Eureka123*`, `admin` / `Admin123*`.
QR de prueba: `3f1c9a2e-5b7d-4e8a-9c6f-1a2b3c4d5e6f` (activo), `...000000000001` (inactivo), `...000000000002` (expirado).

> En el emulador la ubicación por defecto es California: si el teléfono está a más de 150 km de las agencias, el mapa usa el centro de Quito. Se puede fijar una ubicación de Quito en *Extended controls → Location* o tocar el mapa para cambiar el origen.

## Estructura

```
├── App.cs, MauiProgram.cs        Arranque (NavigationPage)
├── Api/EurekaApi.cs              Cliente HTTP, modelos, cookie de sesión y cabecera X-EurekaBank-Client
├── Paginas/                      Login, inicio, cuentas, movimientos, conversión, pago QR, historial, agencias
├── Resources/Raw/mapa_agencias.html   Mapa (Leaflet + OSM + OSRM), compartido con el CLIMOV Java
└── Platforms/Android/            Manifiesto (internet, cámara, ubicación) y actividad principal
```

# EUREKABANK – Mashup Web (Java 21 + Jakarta EE 10 + Hibernate + MySQL en AWS RDS)

Proyecto base del *Taller Mashup EurekaBank*. Todos parten de este código.

## Estructura

```
src/main/java/ec/edu/monster/
├── controller/    Servlets: login, cuentas, movimientos, conversión, pagos QR, agencias
├── model/         Entidades JPA: Cliente, Usuario, Cuenta, Movimiento, Establecimiento, CodigoQR, Pago, Agencia
├── repository/    Acceso a datos con JPA
├── service/       Reglas de negocio (cuentas, conversión, pagos QR, agencias)
├── integration/   FrankfurterClient (tasas de cambio) y QRGenerator (ZXing)
└── config/        JpaUtil (EntityManagerFactory), PersistenceBootstrap y PruebaConexion
src/main/resources/META-INF/persistence.xml   Unidad EurekaBankPU (RESOURCE_LOCAL)
src/main/webapp/                              index.jsp, css, js, WEB-INF/views
database/                                     Scripts SQL
```

## Requisitos

> Funciona en **Payara 6** (el del taller) y en **Payara 7**. En Payara 7 hubo que ajustar dos cosas: el servidor
> crea su propia copia de la unidad de persistencia al desplegar (por eso `persistence.xml` no valida el esquema
> ni usa mejora de bytecode; la validación la hace `JpaUtil`), y `JpaUtil` usa `HibernatePersistenceProvider`
> directamente porque `Persistence.createEntityManagerFactory()` le preguntaba primero a EclipseLink.

- JDK 21, Apache NetBeans 21+, Payara Server 6
- Maven no hace falta instalarlo: usar `./mvnw` (o `mvnw.cmd` en Windows). NetBeans abre el proyecto directamente (File → Open Project → esta carpeta).

## 1. Base de datos en AWS RDS

1. Consola AWS → RDS → **Create database** → MySQL 8.x, plantilla *Free tier*.
2. Identificador `eurekabank-mysql`, usuario maestro `admin_eureka`, contraseña robusta.
3. Conectividad: *Public access = Yes* (solo para el taller) y en el **Security Group** agregar regla de entrada
   `MySQL/Aurora 3306` **solo con la IP de cada integrante** (no `0.0.0.0/0`).
4. Copiar el **endpoint** (ej. `eurekabank-mysql.xxxxx.us-east-1.rds.amazonaws.com`).
5. Desde MySQL Workbench, conectado con `admin_eureka`, ejecutar en orden:
   - `database/01_schema.sql` – crea `eurekabank_db` y las tablas
   - `database/02_datos_prueba.sql` – datos de prueba
   - `database/03_usuario_app.sql` – usuario `eureka_app` con permisos limitados (cambiar la clave antes)

> Cambio respecto al taller: `cuentas.moneda` es `VARCHAR(3)` y no `CHAR(3)`. Con `CHAR(3)` Hibernate
> (`hbm2ddl.auto=validate`) falla: *wrong column type encountered in column [moneda]... found [char], expecting [varchar(3)]*.

Usuarios de prueba (contraseñas con hash BCrypt real):

| usuario | contraseña | rol |
|---|---|---|
| jperez | `Eureka123*` | CLIENTE |
| mlopez | `Eureka123*` | CLIENTE |
| admin  | `Admin123*`  | ADMIN |

El conjunto de datos inicial incluye una cuenta de demostración para `admin`. Si la base ya estaba creada antes de agregarla, ejecuta una vez `database/07_cuenta_admin.sql` en `eurekabank_db` para crearla sin duplicados.

## 2. Credenciales (no se suben a Git)

`persistence.xml` solo tiene placeholders. `JpaUtil` los reemplaza con estas variables.

**Opción recomendada: archivo `.env`.** Copia `.env.example` como `.env` en la raíz del proyecto y pon
los datos reales. Luego **Clean and Build** y **Run**. Maven lo copia dentro de la app, así que Payara también
lo lee. El `.env` está en `.gitignore`: nunca se sube. El WAR que generes en tu PC lleva tus credenciales:
no lo compartas.

También se pueden definir como variable de entorno (`setx`) o propiedad `-D` de la JVM; si existen,
tienen prioridad sobre el `.env` (orden: `-D` → variable de entorno → `.env`).

| Variable | Ejemplo |
|---|---|
| `EUREKA_DB_URL` | `jdbc:mysql://<endpoint>:3306/eurekabank_db?useSSL=true&fallbackToSystemKeyStore=false&serverTimezone=UTC` |
| `EUREKA_DB_USER` | `eureka_app` |
| `EUREKA_DB_PASSWORD` | la clave que pusieron en `03_usuario_app.sql` |

Para que la cámara del teléfono abra la confirmación de pago, agrega también la URL pública del túnel al `.env`:

```env
EUREKA_PUBLIC_BASE_URL=https://recycled-facedown-traction.ngrok-free.dev
```

El QR codifica `EUREKA_PUBLIC_BASE_URL` + el contexto de despliegue de Payara + `/pago/qr?token=...`. Si ngrok cambia de dirección, actualiza el `.env`, recompila y vuelve a desplegar para que Payara lea el valor nuevo. Si el cliente no inició sesión, después del login volverá a la confirmación del pago.

> `fallbackToSystemKeyStore=false` es obligatorio en Payara: sin él, el driver envía a MySQL el
> certificado de cliente del keystore de Payara y la conexión TLS falla con `SSLHandshakeException: unknown_ca`.

- **Payara**: Admin Console → Configurations → server-config → JVM Settings → JVM Options → agregar
  `-DEUREKA_DB_URL=...`, `-DEUREKA_DB_USER=...`, `-DEUREKA_DB_PASSWORD=...` y reiniciar.
- **NetBeans (Run de una clase main)**: Project Properties → Run → VM Options, con los mismos `-D`.

## 3. Probar que Hibernate conecta

PowerShell:
```powershell
$env:EUREKA_DB_URL="jdbc:mysql://<endpoint>:3306/eurekabank_db?useSSL=true&fallbackToSystemKeyStore=false&serverTimezone=UTC"
$env:EUREKA_DB_USER="eureka_app"
$env:EUREKA_DB_PASSWORD="<clave>"
.\mvnw.cmd compile exec:java
```

Salida esperada (resumen):
```
[OK] EntityManagerFactory creada y esquema validado (hbm2ddl=validate)
[OK] Clientes: 3
[OK] Usuarios: 3
[OK] Cuentas: 3
[OK] Movimientos: 4
CONEXION EXITOSA
```

### Opcional: base de prueba con Docker

La app solo necesita RDS. Docker sirve para tener una base desechable donde correr las pruebas
automáticas (`-DpruebasBD=true`), que crean pagos y cambian saldos y no deben correr contra RDS.

```bash
docker run -d --name eureka-mysql -e MYSQL_ROOT_PASSWORD=root123 -p 3306:3306 mysql:8.4
# esperar ~20 s
cat database/01_schema.sql database/02_datos_prueba.sql database/04_pagos_qr.sql database/05_datos_qr.sql database/06_agencias.sql | docker exec -i eureka-mysql mysql -uroot -proot123
```
y usar `EUREKA_DB_URL=jdbc:mysql://localhost:3306/eurekabank_db?useSSL=true&fallbackToSystemKeyStore=false&serverTimezone=UTC`, usuario `root`.

## Módulo Pagos QR (Parte 2)

Scripts adicionales (ejecutar después de `01` y `02`): `database/04_pagos_qr.sql` (tablas) y
`database/05_datos_qr.sql` (Supermercado Los Andes, cuenta `99000012345` y 3 QR de prueba).

| Ruta | Quién | Qué hace |
|---|---|---|
| `GET /pago-qr` | cliente | Escáner QR con la cámara (html5-qrcode) o ingreso manual del token |
| `GET /pago/qr?token=` | cliente | Identifica el comercio y muestra la confirmación |
| `POST /pago/confirmar` | cliente | Procesa el pago (débito + crédito en una transacción) |
| `GET /pago/comprobante?referencia=` | cliente | Comprobante (solo el dueño del pago) |
| `GET /pagos/historial` | cliente | Historial de pagos QR |
| `GET /qr/imagen?id=` | ADMIN | Imagen PNG del QR para imprimir |

Tokens de prueba: activo `3f1c9a2e-5b7d-4e8a-9c6f-1a2b3c4d5e6f`, inactivo `00000000-0000-4000-8000-000000000001`,
expirado `00000000-0000-4000-8000-000000000002`.

Los servlets usan `clienteId` (`Long`) y `rol` que guarda `LoginServlet` en la sesión, y redirigen a `/login` si no hay sesión.
El dashboard y el menú superior tienen los enlaces "Pagar con QR" e "Historial de pagos".

**Cómo probarlo**
1. Entrar como `admin` / `Admin123*`: el inicio muestra los QR activos de los comercios (Supermercado Los Andes).
2. En otra ventana (o en otro navegador), entrar como `jperez` / `Eureka123*` → *Pagar con QR*, apuntar la cámara
   del portátil al QR de la pantalla (o escribir el token `3f1c9a2e-5b7d-4e8a-9c6f-1a2b3c4d5e6f` a mano).
3. Elegir la cuenta, poner el importe y confirmar → sale el comprobante. El saldo baja en *Mis cuentas*
   y el pago aparece en *Historial de pagos*.

La cámara solo funciona en `localhost` o con HTTPS (regla del navegador).

Diferencias con el código del taller:
- `codigos_qr.token` y `pagos.moneda` son `VARCHAR` (con `CHAR`, `hbm2ddl=validate` falla).
- `PagoService` bloquea las cuentas con `refresh(..., PESSIMISTIC_WRITE)`. Con el `find(..., PESSIMISTIC_WRITE)`
  del taller, la cuenta del comercio ya estaba cargada y su saldo no se relee: en la prueba de 20 pagos
  simultáneos el comercio terminaba con $16 menos.
- La clave de idempotencia se guarda en la sesión ligada al QR (sirve también como token anti-CSRF) y la
  restricción `UNIQUE` de MySQL cubre los envíos simultáneos.
- Las vistas usan JSTL `<c:out>` (escapa HTML) en vez de `<%= %>`.

Pruebas de la matriz QR01–QR16 (**modifican datos: usar una BD de prueba, no la compartida**):
```bash
./mvnw test -DpruebasBD=true
```

## Módulo Agencias y mejor ruta (Parte 3)

Script: `database/06_agencias.sql` (ejecutar después de `01`). Crea la tabla `agencias` con 5 agencias
ilustrativas en Quito, una INACTIVA (prueba MAP04) y una con coordenadas erróneas (prueba MAP12).

| Ruta | Qué hace |
|---|---|
| `GET /agencias` | Mapa (requiere sesión; enlace "Agencias" en el menú y en el inicio) |
| `GET /api/agencias` | JSON con las agencias activas y con coordenadas válidas (público) |

Cómo funciona: el navegador pide la ubicación (Geolocation API) o el cliente toca el mapa para marcarla.
Las agencias se ordenan por cercanía, se propone la más cercana, OSRM calcula las rutas alternativas y
el cliente elige la más rápida, la más corta o cualquiera tocándola. Muestra instrucciones paso a paso en español.

Diferencias con el código del taller:
- `estado` es `VARCHAR(20)` con `CHECK`, no `ENUM` (con `ENUM`, `hbm2ddl=validate` falla).
- El servlet usa `JpaUtil` (el taller crea una segunda `EntityManagerFactory`) y Jackson con un DTO
  (el taller agrega Gson y serializa la entidad).
- Si se deniega el GPS, la ubicación se marca tocando el mapa (el taller lo recomienda pero no lo implementa).
- La consulta a OSRM tiene un tiempo máximo de 15 s; si OSRM no responde, se avisa y la página sigue funcionando.
- Leaflet se carga con hash de integridad (SRI).

La geolocalización, igual que la cámara, solo funciona en `localhost` o con HTTPS.
El servidor público de OSRM es de demostración: no garantiza disponibilidad ni siempre devuelve alternativas.

## 4. Compilar el WAR

```bash
./mvnw clean package     # genera target/EurekaBankMashup.war para Payara 6
```

## API REST para el cliente móvil

La app móvil `../CLIMOV_EUREKABANK_JAVA` consume JSON en `http://localhost:8080/EurekaBankMashup/api/movil` (`controller/ApiMovilServlet.java`). Usa la misma sesión (cookie) y las mismas reglas de negocio que la web. Toda petición debe llevar la cabecera `X-EurekaBank-Client: movil`, que además protege contra CSRF.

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

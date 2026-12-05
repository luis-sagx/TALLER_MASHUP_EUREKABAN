# Parte 1: banca básica y conversión

Esta entrega completa el núcleo de EurekaBank como una aplicación web Java MVC, desplegada como un WAR. No crea microservicios separados.

## Funcionalidades

- Inicio de sesión con BCrypt, sesión de cliente y cierre de sesión.
- Dashboard con cuentas del cliente.
- Consulta de cuentas y movimientos.
- Depósitos y retiros dentro de una transacción JPA; valida cuenta activa, importe positivo y saldo suficiente, y registra cada operación como movimiento.
- Conversión informativa del saldo con Frankfurter. La aplicación consulta una tasa REST, calcula el equivalente con `BigDecimal` y no altera el saldo.

## Capas y archivos

- Repositorios: `ClienteRepository`, `UsuarioRepository`, `CuentaRepository`, `MovimientoRepository`.
- Servicios: `AutenticacionService`, `ClienteService`, `CuentaService`, `MovimientoService`, `ConversionService`.
- Controladores: `LoginServlet`, `DashboardServlet`, `LogoutServlet`, `CuentaServlet`, `MovimientoServlet`, `ConversionServlet`.
- Integración: `FrankfurterClient`, que lee la respuesta JSON con Jackson.
- Vistas: `login.jsp`, `dashboard.jsp`, `cuentas.jsp`, `movimientos.jsp`, `conversion.jsp`.

## Compilar y ejecutar pruebas automatizadas

Desde la carpeta del proyecto:

```powershell
.\mvnw.cmd test
.\mvnw.cmd package
```

El WAR queda en `target/EurekaBankMashup.war`. Configura Payara 6 y MySQL con `EUREKA_DB_URL`, `EUREKA_DB_USER` y `EUREKA_DB_PASSWORD`, según el README principal.

## Pruebas manuales, tablas 12–16

Requieren MySQL y Payara activos:

| Tabla | Comprobación |
|---|---|
| 12 | Despliega y confirma que Hibernate valida el esquema, conecta con MySQL y presenta el login. `PruebaConexion` consulta clientes, usuarios, cuentas y movimientos. |
| 13 | Inicia sesión como `jperez`; consulta saldos; deposita 500 y retira 300; comprueba saldo y movimiento. Rechaza retiro mayor al saldo, importe cero/negativo, cuenta inexistente e inactiva sin alterar el saldo. |
| 14 | Convierte USD→EUR y EUR→USD; revisa tasa y fecha; prueba la misma moneda. Simula API no disponible y código de moneda no admitido y confirma un error controlado. |
| 15 | Convierte el saldo de una cuenta y confirma que no cambia; repite con Frankfurter no disponible y verifica que las pantallas de banca y movimientos siguen funcionando. |
| 16 | Verifica el flujo JSP → Servlet → Service → Repository/JPA → MySQL; Frankfurter aporta la tasa y Java calcula el importe convertido. |

La tabla 16 del enunciado describe conceptos y capas, no una matriz de casos funcionales. Para probar una cuenta inactiva, cambia su estado temporalmente a `INACTIVA` en MySQL y restáuralo al terminar.

## Correcciones del enunciado aplicadas

- `MovimientoServlet` captura `IllegalArgumentException`, que también cubre `NumberFormatException`, sin un multi-catch inválido.
- `ConversionServlet` implementa `doGet` para mostrar `conversion.jsp`.
- Se agregaron `LoginServlet`, `DashboardServlet` y `LogoutServlet`.

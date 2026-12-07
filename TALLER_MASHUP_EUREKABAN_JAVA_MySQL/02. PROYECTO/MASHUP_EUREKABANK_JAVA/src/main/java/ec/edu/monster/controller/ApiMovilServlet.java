package ec.edu.monster.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ec.edu.monster.integration.QRGenerator;
import ec.edu.monster.model.CodigoQR;
import ec.edu.monster.model.Cuenta;
import ec.edu.monster.model.Establecimiento;
import ec.edu.monster.model.Movimiento;
import ec.edu.monster.model.Pago;
import ec.edu.monster.model.Usuario;
import ec.edu.monster.repository.PagoRepository;
import ec.edu.monster.service.AutenticacionService;
import ec.edu.monster.service.ConversionService;
import ec.edu.monster.service.CuentaService;
import ec.edu.monster.service.MovimientoService;
import ec.edu.monster.service.PagoService;
import ec.edu.monster.service.QRService;
import ec.edu.monster.service.ResultadoConversion;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.hibernate.Hibernate;

/**
 * API REST (JSON) que consume el cliente móvil CLIMOV_EUREKABANK_JAVA.
 *
 * Usa la misma sesión que la web (cookie JSESSIONID) y los mismos servicios y reglas de negocio.
 * Toda petición debe enviar la cabecera X-EurekaBank-Client: movil; un navegador no puede
 * enviarla desde otro sitio sin permiso CORS, por lo que también protege contra CSRF.
 *
 * POST /api/movil/login        {username, password}
 * POST /api/movil/logout
 * GET  /api/movil/cuentas
 * GET  /api/movil/movimientos
 * POST /api/movil/operacion    {cuentaId, tipo: DEPOSITO|RETIRO, monto}
 * GET  /api/movil/monedas
 * GET  /api/movil/conversion?cuentaId=&moneda=
 * GET  /api/movil/qr?contenido=   (texto leído del QR: emite la clave de idempotencia)
 * POST /api/movil/pagos        {token, cuentaId, importe, claveIdempotencia}
 * GET  /api/movil/qr/codigos   (ADMIN) códigos QR vigentes de los comercios, con su imagen PNG en Base64
 * GET  /api/movil/pagos        (cliente: sus pagos; admin: pagos recibidos)
 */
@WebServlet("/api/movil/*")
public class ApiMovilServlet extends ServletBase {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(ApiMovilServlet.class.getName());
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String CABECERA = "X-EurekaBank-Client";
    private static final List<String> MONEDAS = List.of("USD", "EUR", "GBP", "CAD", "JPY", "CHF", "AUD");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final Pattern TOKEN = Pattern.compile(
        "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    private final transient AutenticacionService autenticacion = new AutenticacionService();
    private final transient CuentaService cuentas = new CuentaService();
    private final transient MovimientoService movimientos = new MovimientoService();
    private final transient ConversionService conversion = new ConversionService();
    private final transient QRService qr = new QRService();
    private final transient PagoService pagos = new PagoService();
    private final transient PagoRepository pagoRepositorio = new PagoRepository();
    private final transient QRGenerator generadorQR = new QRGenerator();

    /** Error de la API con su código HTTP. */
    private static final class ApiError extends RuntimeException {
        private static final long serialVersionUID = 1L;
        private final int estado;

        ApiError(int estado, String mensaje) {
            super(mensaje);
            this.estado = estado;
        }
    }

    @Override
    protected void procesarGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        atender(req, res, () -> switch (ruta(req)) {
            case "/cuentas" -> listarCuentas(req);
            case "/movimientos" -> listarMovimientos(req);
            case "/monedas" -> MONEDAS;
            case "/conversion" -> convertir(req);
            case "/qr" -> validarQR(req);
            case "/qr/codigos" -> codigosQR(req);
            case "/pagos" -> historial(req);
            default -> throw new ApiError(HttpServletResponse.SC_NOT_FOUND, "Recurso no encontrado.");
        });
    }

    @Override
    protected void procesarPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        atender(req, res, () -> switch (ruta(req)) {
            case "/login" -> login(req);
            case "/logout" -> logout(req);
            case "/operacion" -> operar(req);
            case "/pagos" -> pagar(req);
            default -> throw new ApiError(HttpServletResponse.SC_NOT_FOUND, "Recurso no encontrado.");
        });
    }

    @FunctionalInterface
    private interface Accion {
        Object ejecutar() throws IOException;
    }

    private void atender(HttpServletRequest req, HttpServletResponse res, Accion accion) throws IOException {
        req.setCharacterEncoding("UTF-8");
        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        res.setHeader("Cache-Control", "no-store");
        try {
            if (!"movil".equals(req.getHeader(CABECERA))) {
                throw new ApiError(HttpServletResponse.SC_BAD_REQUEST, "Falta la cabecera " + CABECERA + ": movil.");
            }
            Object resultado = accion.ejecutar();
            if (resultado == null) {
                res.setStatus(HttpServletResponse.SC_NO_CONTENT);
            } else {
                JSON.writeValue(res.getWriter(), resultado);
            }
        } catch (ApiError e) {
            responderError(res, e.estado, e.getMessage());
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Error en la API móvil " + req.getPathInfo(), e);
            responderError(res, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                "Ocurrió un error interno. Intente nuevamente más tarde.");
        }
    }

    private static void responderError(HttpServletResponse res, int estado, String mensaje) throws IOException {
        res.setStatus(estado);
        JSON.writeValue(res.getWriter(), Map.of("error", mensaje));
    }

    private static String ruta(HttpServletRequest req) {
        return req.getPathInfo() == null ? "/" : req.getPathInfo();
    }

    // ------------------------------------------------------------------ sesión

    private Object login(HttpServletRequest req) throws IOException {
        JsonNode body = cuerpo(req);
        Usuario usuario = autenticacion.autenticar(texto(body, "username"), texto(body, "password"))
            .orElseThrow(() -> new ApiError(HttpServletResponse.SC_UNAUTHORIZED, "Usuario o contraseña incorrectos."));
        HttpSession previa = req.getSession(false);
        if (previa != null) previa.invalidate();
        HttpSession session = req.getSession(true);
        session.setAttribute(SesionUtil.CLIENTE_ID, usuario.getCliente().getIdCliente());
        session.setAttribute("username", usuario.getUsername());
        session.setAttribute(SesionUtil.ROL, usuario.getRol());
        session.setAttribute("nombre", usuario.getCliente().getNombreCompleto());
        session.setMaxInactiveInterval(30 * 60);
        return mapa("nombre", usuario.getCliente().getNombreCompleto(),
            "username", usuario.getUsername(), "rol", usuario.getRol());
    }

    private Object logout(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session != null) session.invalidate();
        return null;
    }

    private static Long clienteId(HttpServletRequest req) {
        Long id = SesionUtil.clienteAutenticado(req);
        if (id == null) {
            throw new ApiError(HttpServletResponse.SC_UNAUTHORIZED, "La sesión expiró. Inicie sesión nuevamente.");
        }
        return id;
    }

    // ------------------------------------------------------- cuentas y movimientos

    private Object listarCuentas(HttpServletRequest req) {
        return cuentas.listarPorCliente(clienteId(req)).stream().map(ApiMovilServlet::cuentaJson).toList();
    }

    private Object listarMovimientos(HttpServletRequest req) {
        return movimientos.listarPorCliente(clienteId(req)).stream().map(ApiMovilServlet::movimientoJson).toList();
    }

    private Object operar(HttpServletRequest req) throws IOException {
        Long id = clienteId(req);
        JsonNode body = cuerpo(req);
        String tipo = texto(body, "tipo");
        Long cuentaId = numero(body, "cuentaId");
        BigDecimal monto = decimal(body, "monto");
        try {
            if ("DEPOSITO".equals(tipo)) cuentas.depositar(cuentaId, id, monto);
            else if ("RETIRO".equals(tipo)) cuentas.retirar(cuentaId, id, monto);
            else throw new ApiError(HttpServletResponse.SC_BAD_REQUEST, "Tipo de operación inválido.");
        } catch (IllegalArgumentException e) {
            throw new ApiError(HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        }
        return mapa("mensaje", "DEPOSITO".equals(tipo)
            ? "Depósito registrado correctamente." : "Retiro registrado correctamente.");
    }

    // ---------------------------------------------------- conversión (Frankfurter)

    private Object convertir(HttpServletRequest req) {
        Long id = clienteId(req);
        try {
            Cuenta cuenta = cuentas.obtenerCuentaCliente(Long.valueOf(req.getParameter("cuentaId")), id);
            ResultadoConversion r = conversion.convertir(cuenta.getSaldo(), cuenta.getMoneda(), req.getParameter("moneda"));
            return mapa("importeOriginal", r.importeOriginal(), "monedaOrigen", r.monedaOrigen(),
                "importeConvertido", r.importeConvertido(), "monedaDestino", r.monedaDestino(),
                "tasa", r.tasa(), "fechaTasa", r.fechaTasa().toString());
        } catch (IllegalArgumentException e) {   // incluye NumberFormatException
            throw new ApiError(HttpServletResponse.SC_BAD_REQUEST,
                e instanceof NumberFormatException ? "Seleccione una cuenta." : e.getMessage());
        } catch (IllegalStateException e) {
            LOG.log(Level.WARNING, "Frankfurter no respondió", e);
            throw new ApiError(HttpServletResponse.SC_BAD_GATEWAY,
                "No se pudo consultar el servicio de tasas. Intenta nuevamente más tarde.");
        }
    }

    // ------------------------------------------------------------------ pagos QR

    /** Valida el contenido del QR y emite la clave de idempotencia de este pago. */
    private Object validarQR(HttpServletRequest req) {
        clienteId(req);
        String token = extraerToken(req.getParameter("contenido"));
        if (token == null) {
            throw new ApiError(HttpServletResponse.SC_BAD_REQUEST, "El código QR no tiene un formato válido.");
        }
        Establecimiento comercio = qr.buscarVigente(token)
            .orElseThrow(() -> new ApiError(HttpServletResponse.SC_NOT_FOUND,
                "El código QR no existe, está inactivo o ha expirado."))
            .getEstablecimiento();
        String clave = UUID.randomUUID().toString();
        PagosPendientes.de(req.getSession()).registrar(clave, token);
        return mapa("token", token, "claveIdempotencia", clave,
            "establecimiento", mapa("nombre", comercio.getNombre(), "ruc", comercio.getRuc(),
                "direccion", comercio.getDireccion()));
    }

    /** Códigos QR vigentes de los comercios (lo mismo que muestra el panel web del administrador). */
    private Object codigosQR(HttpServletRequest req) {
        clienteId(req);
        if (!SesionUtil.esAdmin(req)) {
            throw new ApiError(HttpServletResponse.SC_FORBIDDEN, "Solo el administrador puede ver los códigos QR de los comercios.");
        }
        return qr.listarVigentes().stream().map(c -> {
            Establecimiento e = c.getEstablecimiento();
            return mapa("id", c.getIdQR(), "token", c.getToken(),
                "establecimiento", mapa("nombre", e.getNombre(), "ruc", e.getRuc(), "direccion", e.getDireccion()),
                "imagen", Base64.getEncoder().encodeToString(imagenQR(req, c)));
        }).toList();
    }

    /** Imagen con el enlace público (como la web); sin EUREKA_PUBLIC_BASE_URL usa EUREKABANK|PAY|token. */
    private byte[] imagenQR(HttpServletRequest req, CodigoQR c) {
        try {
            Optional<byte[]> imagen = qr.generarImagen(c.getIdQR(), req.getContextPath());
            if (imagen.isPresent()) return imagen.get();
        } catch (IllegalArgumentException | IllegalStateException e) {
            LOG.fine("QR sin URL pública: " + e.getMessage());
        }
        return generadorQR.generarQR("EUREKABANK|PAY|" + c.getToken());
    }

    private Object pagar(HttpServletRequest req) throws IOException {
        Long id = clienteId(req);
        JsonNode body = cuerpo(req);
        String token = texto(body, "token");
        String clave = texto(body, "claveIdempotencia");
        PagosPendientes pendientes = PagosPendientes.de(req.getSession());
        if (!pendientes.esValida(clave, token)) {
            throw new ApiError(HttpServletResponse.SC_CONFLICT,
                "La solicitud de pago no es válida o ya fue procesada. Escanee el código QR nuevamente.");
        }
        try {
            String referencia = pagos.procesarPago(id, numero(body, "cuentaId"), token, decimal(body, "importe"), clave);
            pendientes.consumir(clave);
            return pagoRepositorio.buscarComprobante(referencia, id)
                .<Object>map(ApiMovilServlet::pagoJson)
                .orElseGet(() -> mapa("referencia", referencia));
        } catch (IllegalStateException e) {            // RN11: ya procesado
            pendientes.consumir(clave);
            throw new ApiError(HttpServletResponse.SC_CONFLICT, "Este pago ya fue procesado anteriormente.");
        } catch (IllegalArgumentException e) {         // reglas de negocio
            throw new ApiError(HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (SecurityException e) {                // cuenta ajena
            throw new ApiError(HttpServletResponse.SC_FORBIDDEN, "La cuenta no pertenece al cliente.");
        }
    }

    private Object historial(HttpServletRequest req) {
        Long id = clienteId(req);
        List<Pago> lista = SesionUtil.esAdmin(req) ? pagoRepositorio.listarTodos() : pagoRepositorio.listarPorCliente(id);
        return lista.stream().map(ApiMovilServlet::pagoJson).toList();
    }

    /** Acepta "EUREKABANK|PAY|token", un enlace .../pago/qr?token=... o el token solo. */
    static String extraerToken(String contenido) {
        if (contenido == null) return null;
        Matcher m = TOKEN.matcher(contenido);
        return m.find() ? m.group().toLowerCase() : null;
    }

    // ------------------------------------------------------------------ JSON

    private static Map<String, Object> cuentaJson(Cuenta c) {
        return mapa("id", c.getIdCuenta(), "numeroCuenta", c.getNumeroCuenta(), "tipo", c.getTipo(),
            "saldo", c.getSaldo(), "moneda", c.getMoneda(), "estado", c.getEstado());
    }

    private static Map<String, Object> movimientoJson(Movimiento m) {
        return mapa("id", m.getIdMovimiento(), "fecha", m.getFecha() == null ? null : m.getFecha().format(FECHA),
            "numeroCuenta", m.getCuenta().getNumeroCuenta(), "tipo", m.getTipo(), "descripcion", m.getDescripcion(),
            "valor", m.getValor(), "saldoResultante", m.getSaldoResultante());
    }

    private static Map<String, Object> pagoJson(Pago p) {
        // listarPorCliente no carga el cliente ni la cuenta: solo se leen si ya están inicializados.
        boolean conCliente = Hibernate.isInitialized(p.getCliente());
        boolean conCuenta = Hibernate.isInitialized(p.getCuentaOrigen());
        return mapa("referencia", p.getReferencia(),
            "cliente", conCliente ? p.getCliente().getNombreCompleto() : null,
            "numeroCuenta", conCuenta ? p.getCuentaOrigen().getNumeroCuenta() : null,
            "establecimiento", p.getEstablecimiento().getNombre(), "ruc", p.getEstablecimiento().getRuc(),
            "importe", p.getImporte(), "moneda", p.getMoneda(), "estado", p.getEstado(),
            "fecha", p.getFechaPago() == null ? null : p.getFechaPago().format(FECHA));
    }

    private static Map<String, Object> mapa(Object... claveValor) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < claveValor.length; i += 2) m.put((String) claveValor[i], claveValor[i + 1]);
        return m;
    }

    // -------------------------------------------------------- lectura del cuerpo

    private static JsonNode cuerpo(HttpServletRequest req) throws IOException {
        try {
            JsonNode body = JSON.readTree(req.getReader());
            if (body == null || !body.isObject()) throw new ApiError(HttpServletResponse.SC_BAD_REQUEST, "Cuerpo JSON inválido.");
            return body;
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new ApiError(HttpServletResponse.SC_BAD_REQUEST, "Cuerpo JSON inválido.");
        }
    }

    private static String texto(JsonNode body, String campo) {
        JsonNode v = body.get(campo);
        return v == null || v.isNull() ? null : v.asText();
    }

    private static Long numero(JsonNode body, String campo) {
        JsonNode v = body.get(campo);
        if (v == null || !v.canConvertToLong()) throw new ApiError(HttpServletResponse.SC_BAD_REQUEST, "Seleccione una cuenta.");
        return v.asLong();
    }

    private static BigDecimal decimal(JsonNode body, String campo) {
        JsonNode v = body.get(campo);
        try {
            return new BigDecimal(v.asText());
        } catch (NullPointerException | NumberFormatException e) {
            throw new ApiError(HttpServletResponse.SC_BAD_REQUEST, "El monto no es válido.");
        }
    }
}

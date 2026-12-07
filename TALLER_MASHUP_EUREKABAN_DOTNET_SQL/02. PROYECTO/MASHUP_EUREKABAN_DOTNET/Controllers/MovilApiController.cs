using System.Text.RegularExpressions;
using MashupDotnet.Repositories;
using MashupDotnet.Services;
using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.Filters;
using QRCoder;

namespace MashupDotnet.Controllers;

/// <summary>
/// API REST (JSON) que consume el cliente móvil CLIMOV_EUREKABANK_DOTNET.
/// Usa la misma sesión que la web (cookie .EurekaBank.Session) y las mismas reglas de negocio.
/// Todas las peticiones deben enviar la cabecera X-EurekaBank-Client: movil; un navegador no
/// puede enviarla desde otro sitio sin permiso CORS, así que también protege contra CSRF.
/// </summary>
[ApiController]
[Route("api/movil")]
[IgnoreAntiforgeryToken]
public sealed partial class MovilApiController(
    AuthenticationService authentication, BankRepository bank, QrRepository qr, ConversionService conversion,
    ILogger<MovilApiController> logger) : ControllerBase, IActionFilter
{
    public const string ClientHeader = "X-EurekaBank-Client";
    private static readonly string[] Monedas = ["USD", "EUR", "GBP", "CAD", "JPY", "CHF", "AUD"];

    private long? ClienteId => long.TryParse(HttpContext.Session.GetString("clienteId"), out var id) ? id : null;
    private bool EsAdmin => HttpContext.Session.GetString("rol") == "ADMIN";

    public sealed record LoginRequest(string? Username, string? Password);
    public sealed record OperacionRequest(long CuentaId, string? Tipo, decimal Monto);
    public sealed record PagoRequest(string? Token, long CuentaId, decimal Importe, string? ClaveIdempotencia);

    [NonAction]
    public void OnActionExecuting(ActionExecutingContext context)
    {
        if (!string.Equals(Request.Headers[ClientHeader], "movil", StringComparison.Ordinal))
            context.Result = Error(StatusCodes.Status400BadRequest, $"Falta la cabecera {ClientHeader}: movil.");
    }

    [NonAction]
    public void OnActionExecuted(ActionExecutedContext context) { }

    [HttpPost("login")]
    public async Task<IActionResult> Login([FromBody] LoginRequest body, CancellationToken ct)
    {
        var user = await authentication.AutenticarAsync(body.Username ?? "", body.Password ?? "", ct);
        if (user is null) return Error(StatusCodes.Status401Unauthorized, "Usuario o contraseña incorrectos.");
        HttpContext.Session.Clear();
        HttpContext.Session.SetString("clienteId", user.ClienteId.ToString());
        HttpContext.Session.SetString("username", user.Username);
        HttpContext.Session.SetString("rol", user.Rol);
        return Ok(new { nombre = user.Cliente.NombreCompleto, username = user.Username, rol = user.Rol });
    }

    [HttpPost("logout")]
    public IActionResult Logout() { HttpContext.Session.Clear(); return NoContent(); }

    [HttpGet("cuentas")]
    public async Task<IActionResult> Cuentas(CancellationToken ct)
    {
        if (ClienteId is not { } id) return NoAutenticado();
        var cuentas = await bank.ListarCuentasAsync(id, ct);
        return Ok(cuentas.Select(c => new { id = c.Id, numeroCuenta = c.NumeroCuenta, tipo = c.Tipo, saldo = c.Saldo, moneda = c.Moneda, estado = c.Estado }));
    }

    [HttpGet("movimientos")]
    public async Task<IActionResult> Movimientos(CancellationToken ct)
    {
        if (ClienteId is not { } id) return NoAutenticado();
        var movimientos = await bank.ListarMovimientosAsync(id, ct);
        return Ok(movimientos.Select(m => new
        {
            id = m.Id, fecha = m.Fecha.ToString("yyyy-MM-dd HH:mm"), numeroCuenta = m.NumeroCuenta, tipo = m.Tipo,
            descripcion = m.Descripcion, valor = m.Valor, saldoResultante = m.SaldoResultante
        }));
    }

    [HttpPost("operacion")]
    public async Task<IActionResult> Operar([FromBody] OperacionRequest body, CancellationToken ct)
    {
        if (ClienteId is not { } id) return NoAutenticado();
        if (body.Tipo is not ("DEPOSITO" or "RETIRO")) return Error(StatusCodes.Status400BadRequest, "Tipo de operación inválido.");
        try
        {
            await bank.OperarCuentaAsync(body.CuentaId, id, body.Monto, body.Tipo == "DEPOSITO", ct);
            return Ok(new { mensaje = body.Tipo == "DEPOSITO" ? "Depósito registrado correctamente." : "Retiro registrado correctamente." });
        }
        catch (Exception ex) when (ex is ArgumentException or InvalidOperationException)
        {
            return Error(StatusCodes.Status400BadRequest, ex is ArgumentException ? "El monto no es válido." : ex.Message);
        }
    }

    [HttpGet("conversion")]
    public async Task<IActionResult> Convertir(long cuentaId, string? moneda, CancellationToken ct)
    {
        if (ClienteId is not { } id) return NoAutenticado();
        try
        {
            var cuenta = await bank.ObtenerCuentaClienteAsync(cuentaId, id, ct) ?? throw new ArgumentException("No se encontró la cuenta seleccionada.");
            var r = await conversion.ConvertirAsync(cuenta.Saldo, cuenta.Moneda, moneda ?? "", ct);
            return Ok(new
            {
                importeOriginal = r.ImporteOriginal, monedaOrigen = r.MonedaOrigen, importeConvertido = r.ImporteConvertido,
                monedaDestino = r.MonedaDestino, tasa = r.Tasa, fechaTasa = r.FechaTasa.ToString("yyyy-MM-dd")
            });
        }
        catch (ArgumentException ex) { return Error(StatusCodes.Status400BadRequest, ex.Message); }
        catch (Exception ex)
        {
            logger.LogWarning(ex, "Frankfurter no respondió");
            return Error(StatusCodes.Status502BadGateway, "No se pudo consultar el servicio de tasas. Intenta nuevamente más tarde.");
        }
    }

    [HttpGet("monedas")]
    public IActionResult ListarMonedas() => Ok(Monedas);

    /// <summary>Valida el QR escaneado y emite la clave de idempotencia para confirmar el pago.</summary>
    [HttpGet("qr")]
    public async Task<IActionResult> ValidarQr(string? contenido, CancellationToken ct)
    {
        if (ClienteId is null) return NoAutenticado();
        var token = ExtraerToken(contenido);
        if (token is null) return Error(StatusCodes.Status400BadRequest, "El código QR no tiene un formato válido.");
        var codigo = await qr.BuscarVigenteAsync(token, ct);
        if (codigo is null) return Error(StatusCodes.Status404NotFound, "El código QR no existe, está inactivo o ha expirado.");
        var clave = Guid.NewGuid().ToString();
        HttpContext.Session.SetString("pago:" + clave, token);
        var e = codigo.Establecimiento;
        return Ok(new { token, claveIdempotencia = clave, establecimiento = new { nombre = e.Nombre, ruc = e.Ruc, direccion = e.Direccion } });
    }

    /// <summary>QR vigentes de los comercios (solo ADMIN), como el panel web, con la imagen PNG en Base64.</summary>
    [HttpGet("qr/codigos")]
    public async Task<IActionResult> CodigosQr(CancellationToken ct)
    {
        if (ClienteId is null) return NoAutenticado();
        if (!EsAdmin) return Error(StatusCodes.Status403Forbidden, "Solo el administrador puede ver los códigos QR de los comercios.");
        var lista = new List<object>();
        foreach (var c in await bank.ListarCodigosQrVigentesAsync(ct))
        {
            byte[]? imagen = null;
            try { imagen = await qr.ObtenerImagenAsync(c.Id, ct); }
            catch (InvalidOperationException) { /* sin EUREKA_PUBLIC_BASE_URL: se usa el formato propio */ }
            imagen ??= ImagenQr("EUREKABANK|PAY|" + c.Token);
            lista.Add(new
            {
                id = c.Id, token = c.Token,
                establecimiento = new { nombre = c.NombreEstablecimiento, ruc = c.Ruc, direccion = (string?)null },
                imagen = Convert.ToBase64String(imagen)
            });
        }
        return Ok(lista);
    }

    private static byte[] ImagenQr(string contenido)
    {
        using var generador = new QRCodeGenerator();
        using var datos = generador.CreateQrCode(contenido, QRCodeGenerator.ECCLevel.Q);
        return new PngByteQRCode(datos).GetGraphic(10);
    }

    [HttpPost("pagos")]
    public async Task<IActionResult> Pagar([FromBody] PagoRequest body, CancellationToken ct)
    {
        if (ClienteId is not { } id) return NoAutenticado();
        var key = "pago:" + body.ClaveIdempotencia;
        if (string.IsNullOrWhiteSpace(body.ClaveIdempotencia) || body.Token is null || HttpContext.Session.GetString(key) != body.Token)
            return Error(StatusCodes.Status409Conflict, "La solicitud de pago no es válida o ya fue procesada. Escanee el código QR nuevamente.");
        try
        {
            var referencia = await qr.ProcesarPagoAsync(id, body.CuentaId, body.Token, body.Importe, body.ClaveIdempotencia!, ct);
            HttpContext.Session.Remove(key);
            var pago = await bank.BuscarComprobanteAsync(referencia, id, EsAdmin, ct);
            return Ok(pago is null ? (object)new { referencia } : PagoJson(pago));
        }
        catch (UnauthorizedAccessException) { return Error(StatusCodes.Status403Forbidden, "La cuenta no pertenece al cliente."); }
        catch (ArgumentException ex) { return Error(StatusCodes.Status400BadRequest, ex.Message); }
        catch (InvalidOperationException ex) { HttpContext.Session.Remove(key); return Error(StatusCodes.Status409Conflict, ex.Message); }
        catch (Exception ex)
        {
            logger.LogError(ex, "Error al procesar pago QR desde el móvil");
            return Error(StatusCodes.Status500InternalServerError, "No se pudo procesar el pago. No se realizó ningún débito. Intente más tarde.");
        }
    }

    /// <summary>Historial: el cliente ve sus pagos; el admin, los pagos recibidos de todos.</summary>
    [HttpGet("pagos")]
    public async Task<IActionResult> Historial(CancellationToken ct)
    {
        if (ClienteId is not { } id) return NoAutenticado();
        var pagos = EsAdmin ? await bank.ListarTodosPagosAsync(ct) : await bank.ListarPagosClienteAsync(id, ct);
        return Ok(pagos.Select(PagoJson));
    }

    private static object PagoJson(Models.Pago p) => new
    {
        referencia = p.Referencia, cliente = p.ClienteNombre, numeroCuenta = p.NumeroCuentaOrigen,
        establecimiento = p.NombreEstablecimiento, ruc = p.Ruc, importe = p.Importe, moneda = p.Moneda,
        estado = p.Estado, fecha = p.FechaPago?.ToString("yyyy-MM-dd HH:mm")
    };

    /// <summary>Acepta "EUREKABANK|PAY|token", un enlace .../pago/qr?token=... o el token solo.</summary>
    private static string? ExtraerToken(string? contenido)
    {
        if (string.IsNullOrWhiteSpace(contenido)) return null;
        var m = TokenRegex().Match(contenido);
        return m.Success ? m.Value.ToLowerInvariant() : null;
    }

    [GeneratedRegex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")]
    private static partial Regex TokenRegex();

    private ObjectResult NoAutenticado() => Error(StatusCodes.Status401Unauthorized, "La sesión expiró. Inicie sesión nuevamente.");
    private static ObjectResult Error(int status, string mensaje) => new(new { error = mensaje }) { StatusCode = status };
}

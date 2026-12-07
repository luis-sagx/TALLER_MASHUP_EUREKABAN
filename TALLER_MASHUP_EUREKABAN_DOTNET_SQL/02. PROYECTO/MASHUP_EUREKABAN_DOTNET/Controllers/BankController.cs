using MashupDotnet.Models;
using MashupDotnet.Repositories;
using MashupDotnet.Services;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;

namespace MashupDotnet.Controllers;

[Route("")]
public sealed class BankController(BankRepository bank, AgencyRepository agencies, ConversionService conversion, ILogger<BankController> logger) : Controller
{
    private long? ClienteId => long.TryParse(HttpContext.Session.GetString("clienteId"), out var id) ? id : null;
    private bool EsAdmin => HttpContext.Session.GetString("rol") == "ADMIN";

    [HttpGet("")]
    public IActionResult Index() => Redirect(ClienteId.HasValue ? "/dashboard" : "/login");

    [HttpGet("dashboard")]
    public async Task<IActionResult> Dashboard(CancellationToken ct)
    {
        if (!ClienteId.HasValue) return Redirect("/login");
        var cliente = await bank.ObtenerClienteAsync(ClienteId.Value, ct);
        if (cliente is null) { HttpContext.Session.Clear(); return Redirect("/login"); }
        var model = new DashboardViewModel(cliente, await bank.ListarCuentasAsync(cliente.Id, ct),
            EsAdmin ? await bank.ListarCodigosQrVigentesAsync(ct) : [], EsAdmin);
        return View("Dashboard", model);
    }

    [HttpGet("cuentas")]
    public async Task<IActionResult> Cuentas(string? resultado, CancellationToken ct)
    {
        if (!ClienteId.HasValue) return Redirect("/login");
        var message = resultado switch { "deposito" => "Depósito registrado correctamente.", "retiro" => "Retiro registrado correctamente.", "error" => "No se pudo completar la operación. Revisa el importe y el saldo.", _ => null };
        return View("Cuentas", new OperacionResultado(message, await bank.ListarCuentasAsync(ClienteId.Value, ct)));
    }

    [HttpGet("movimientos")]
    public async Task<IActionResult> Movimientos(CancellationToken ct)
    {
        if (!ClienteId.HasValue) return Redirect("/login");
        return View("Movimientos", await bank.ListarMovimientosAsync(ClienteId.Value, ct));
    }

    [HttpPost("movimientos")]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Operar(long cuentaId, string tipo, decimal monto, CancellationToken ct)
    {
        if (!ClienteId.HasValue) return Redirect("/login");
        try
        {
            if (tipo is not ("DEPOSITO" or "RETIRO")) throw new ArgumentException("Tipo de operación inválido.");
            await bank.OperarCuentaAsync(cuentaId, ClienteId.Value, monto, tipo == "DEPOSITO", ct);
            return Redirect($"/cuentas?resultado={(tipo == "DEPOSITO" ? "deposito" : "retiro")}");
        }
        catch (Exception ex) when (ex is ArgumentException or InvalidOperationException or DbUpdateException or Microsoft.Data.SqlClient.SqlException)
        { return Redirect("/cuentas?resultado=error"); }
    }

    [HttpGet("conversion")]
    public async Task<IActionResult> Conversion(CancellationToken ct)
    {
        if (!ClienteId.HasValue) return Redirect("/login");
        return View("Conversion", new ConversionViewModel(await bank.ListarCuentasAsync(ClienteId.Value, ct), Monedas));
    }

    [HttpPost("conversion")]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> ConversionPost(long cuentaId, string monedaDestino, CancellationToken ct)
    {
        if (!ClienteId.HasValue) return Redirect("/login");
        var cuentas = await bank.ListarCuentasAsync(ClienteId.Value, ct);
        try
        {
            var cuenta = await bank.ObtenerCuentaClienteAsync(cuentaId, ClienteId.Value, ct) ?? throw new ArgumentException("No se encontró la cuenta seleccionada.");
            var result = await conversion.ConvertirAsync(cuenta.Saldo, cuenta.Moneda, monedaDestino, ct);
            return View("Conversion", new ConversionViewModel(cuentas, Monedas, cuentaId, result));
        }
        catch (ArgumentException ex) { return View("Conversion", new ConversionViewModel(cuentas, Monedas, cuentaId, null, ex.Message)); }
        catch (Exception) { return View("Conversion", new ConversionViewModel(cuentas, Monedas, cuentaId, null, "No se pudo consultar el servicio de tasas. Intenta nuevamente más tarde.")); }
    }

    [HttpGet("agencias")]
    public IActionResult Agencias() => ClienteId.HasValue ? View("Agencias") : Redirect("/login");

    [HttpGet("api/agencias")]
    public async Task<IActionResult> ApiAgencias(CancellationToken ct)
    {
        Response.Headers.CacheControl = "no-cache";
        try { return Json(await agencies.ListarDisponiblesAsync(ct)); }
        catch (Exception ex)
        {
            logger.LogError(ex, "Error al consultar las agencias");
            return StatusCode(500, new { error = "No fue posible consultar las agencias" });
        }
    }

    private static readonly string[] Monedas = ["USD", "EUR", "GBP", "CAD", "JPY", "CHF", "AUD"];
}

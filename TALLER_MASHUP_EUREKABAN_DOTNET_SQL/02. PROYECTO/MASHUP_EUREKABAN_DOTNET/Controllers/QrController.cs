using System.Text.RegularExpressions;
using MashupDotnet.Models;
using MashupDotnet.Repositories;
using Microsoft.AspNetCore.Mvc;

namespace MashupDotnet.Controllers;

[Route("")]
public sealed class QrController(QrRepository qr, BankRepository bank) : Controller
{
    private long? ClienteId => long.TryParse(HttpContext.Session.GetString("clienteId"), out var id) ? id : null;
    private bool EsAdmin => HttpContext.Session.GetString("rol") == "ADMIN";

    [HttpGet("pago-qr")]
    public IActionResult Pagar() => ClienteId.HasValue ? View("PagarQr") : Redirect("/login");

    [HttpGet("pago/qr")]
    public async Task<IActionResult> Confirmar(string? token, CancellationToken ct)
    {
        if (!ClienteId.HasValue)
        {
            var returnUrl = "/pago/qr?token=" + Uri.EscapeDataString(token ?? string.Empty);
            return Redirect("/login?returnUrl=" + Uri.EscapeDataString(returnUrl));
        }
        if (!Guid.TryParseExact(token, "D", out _)) return View("ErrorPago", "El código QR no tiene un formato válido.");
        var codigo = await qr.BuscarVigenteAsync(token!, ct);
        if (codigo is null) return View("ErrorPago", "El código QR no existe, está inactivo o ha expirado.");
        var clave = Guid.NewGuid().ToString();
        HttpContext.Session.SetString("pago:" + clave, token!);
        var cuentas = await bank.ListarCuentasAsync(ClienteId.Value, ct);
        return View("ConfirmarPago", new ConfirmarPagoViewModel(codigo.Establecimiento, token!, clave,
            cuentas.Where(c => c.Estado == "ACTIVA").OrderBy(c => c.NumeroCuenta).ToList()));
    }

    [HttpPost("pago/confirmar")]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> ConfirmarPago(string token, string claveIdempotencia, long idCuenta, decimal importe, CancellationToken ct)
    {
        if (!ClienteId.HasValue) return Redirect("/login");
        var key = "pago:" + claveIdempotencia;
        if (string.IsNullOrWhiteSpace(claveIdempotencia) || HttpContext.Session.GetString(key) != token)
            return View("ErrorPago", "La solicitud de pago no es válida o ya fue procesada. Escanee el código QR nuevamente.");
        try
        {
            var reference = await qr.ProcesarPagoAsync(ClienteId.Value, idCuenta, token, importe, claveIdempotencia, ct);
            HttpContext.Session.Remove(key);
            return Redirect("/pago/comprobante?referencia=" + Uri.EscapeDataString(reference));
        }
        catch (UnauthorizedAccessException) { return StatusCode(403); }
        catch (ArgumentException ex) { return View("ErrorPago", ex.Message); }
        catch (InvalidOperationException ex) { HttpContext.Session.Remove(key); return View("ErrorPago", ex.Message); }
        catch { return View("ErrorPago", "No se pudo procesar el pago. No se realizó ningún débito. Intente más tarde."); }
    }

    [HttpGet("pagos/historial")]
    public async Task<IActionResult> Historial(CancellationToken ct)
    {
        if (!ClienteId.HasValue) return Redirect("/login");
        if (EsAdmin) return Redirect("/admin/pagos");
        return View("HistorialPagos", await bank.ListarPagosClienteAsync(ClienteId.Value, ct));
    }

    [HttpGet("admin/pagos")]
    public async Task<IActionResult> PagosRecibidos(CancellationToken ct)
    {
        if (!ClienteId.HasValue) return Redirect("/login");
        if (!EsAdmin) return StatusCode(403);
        var rows = await bank.ListarTodosPagosAsync(ct);
        return View("PagosRecibidos", new AdminPagosViewModel(rows, rows.Where(p => p.Estado == "CONFIRMADO").Sum(p => p.Importe), rows.Select(p => p.ClienteId).Distinct().LongCount()));
    }

    [HttpGet("pago/comprobante")]
    public async Task<IActionResult> Comprobante(string referencia, CancellationToken ct)
    {
        if (!ClienteId.HasValue) return Redirect("/login");
        var pago = await bank.BuscarComprobanteAsync(referencia, ClienteId.Value, EsAdmin, ct);
        return pago is null ? NotFound() : View("Comprobante", pago);
    }

    [HttpGet("qr/imagen")]
    public async Task<IActionResult> Imagen(long? id, CancellationToken ct)
    {
        if (!EsAdmin) return StatusCode(403);
        if (!id.HasValue) return BadRequest();
        var bytes = await qr.ObtenerImagenAsync(id.Value, ct);
        Response.Headers.CacheControl = "no-store";
        return bytes is null ? NotFound() : File(bytes, "image/png");
    }
}

using MashupDotnet.Data;
using MashupDotnet.Data.Entities;
using MashupDotnet.Models;
using Microsoft.Data.SqlClient;
using Microsoft.EntityFrameworkCore;
using QRCoder;

namespace MashupDotnet.Repositories;

public sealed class QrRepository(BankDbContext db, DbConnectionFactory settings)
{
    public async Task<CodigoQr?> BuscarVigenteAsync(string token, CancellationToken ct = default)
    {
        var entity = await db.CodigosQr.AsNoTracking()
            .Include(x => x.Establecimiento)
            .FirstOrDefaultAsync(x => x.Token == token, ct);
        // Solo QR vigentes (pruebas QR03 inactivo y QR04 expirado).
        return entity is null || !EstaVigente(entity) ? null : ToDomain(entity);
    }

    public async Task<byte[]?> ObtenerImagenAsync(long qrId, CancellationToken ct = default)
    {
        var token = await db.CodigosQr.AsNoTracking()
            .Where(x => x.IdQr == qrId && x.Estado == "ACTIVO" && x.Establecimiento.Estado == "ACTIVO")
            .Select(x => x.Token)
            .FirstOrDefaultAsync(ct);
        if (token is null) return null;

        using var generator = new QRCodeGenerator();
        var paymentUrl = settings.CreatePublicUrl($"pago/qr?token={Uri.EscapeDataString(token)}");
        using var data = generator.CreateQrCode(paymentUrl, QRCodeGenerator.ECCLevel.Q);
        var qr = new PngByteQRCode(data);
        return qr.GetGraphic(10);
    }

    public async Task<string> ProcesarPagoAsync(long clienteId, long cuentaOrigenId, string token, decimal importe,
        string claveIdempotencia, CancellationToken ct = default)
    {
        BankRepository.ValidarImporte(importe);
        await using var tx = await db.Database.BeginTransactionAsync(ct);
        try
        {
            if (await db.Pagos.AnyAsync(x => x.ClaveIdempotencia == claveIdempotencia, ct))
                throw new InvalidOperationException("Este pago ya fue procesado anteriormente.");

            // Conserva los bloqueos SQL Server para QR y cuentas dentro de la transacción de EF Core.
            var qr = await db.CodigosQr
                .FromSqlInterpolated($"SELECT * FROM dbo.codigos_qr WITH (UPDLOCK, ROWLOCK) WHERE token = {token}")
                .Include(x => x.Establecimiento)
                .SingleOrDefaultAsync(ct);
            if (qr is null || !EstaVigente(qr))
                throw new ArgumentException("El código QR no existe, está inactivo o ha expirado.");

            var cuentaDestinoId = qr.Establecimiento.CuentaReceptoraId;
            if (cuentaOrigenId == cuentaDestinoId) throw new ArgumentException("Las cuentas no pueden ser iguales.");

            // Bloquear en orden ascendente reduce el riesgo de deadlocks entre pagos cruzados.
            var firstId = Math.Min(cuentaOrigenId, cuentaDestinoId);
            var secondId = Math.Max(cuentaOrigenId, cuentaDestinoId);
            var first = await LockAccountAsync(firstId, ct);
            var second = await LockAccountAsync(secondId, ct);
            var origen = cuentaOrigenId == firstId ? first : second;
            var destino = cuentaDestinoId == firstId ? first : second;

            if (origen is null || destino is null) throw new ArgumentException("No se encontraron las cuentas.");
            if (origen.ClienteId != clienteId) throw new UnauthorizedAccessException("La cuenta no pertenece al cliente.");
            if (origen.Estado != "ACTIVA" || destino.Estado != "ACTIVA") throw new ArgumentException("Alguna cuenta está inactiva.");
            if (origen.Moneda != destino.Moneda) throw new ArgumentException("Las monedas no coinciden.");
            if (origen.Moneda != "USD") throw new ArgumentException("Moneda no habilitada para este pago.");
            if (origen.Saldo < importe) throw new ArgumentException("Saldo insuficiente.");

            var saldoOrigen = origen.Saldo - importe;
            var saldoDestino = destino.Saldo + importe;
            origen.Saldo = saldoOrigen;
            destino.Saldo = saldoDestino;
            var referencia = "EB-" + Guid.NewGuid();
            var fechaPago = DateTime.Now;

            db.Pagos.Add(new PagoEntity
            {
                Referencia = referencia,
                ClienteId = clienteId,
                CuentaOrigenId = cuentaOrigenId,
                EstablecimientoId = qr.EstablecimientoId,
                QrId = qr.IdQr,
                Importe = importe,
                Moneda = origen.Moneda,
                Estado = "CONFIRMADO",
                ClaveIdempotencia = claveIdempotencia,
                FechaPago = fechaPago,
                FechaCreacion = fechaPago
            });
            db.Movimientos.AddRange(
                CrearMovimiento(cuentaOrigenId, "PAGO_QR_SALIDA", importe,
                    $"Pago QR a {qr.Establecimiento.Nombre}", saldoOrigen, fechaPago),
                CrearMovimiento(cuentaDestinoId, "PAGO_QR_ENTRADA", importe,
                    $"Pago recibido: {referencia}", saldoDestino, fechaPago));

            await db.SaveChangesAsync(ct);
            await tx.CommitAsync(ct);
            return referencia;
        }
        catch (DbUpdateException ex) when (ex.GetBaseException() is SqlException { Number: 2601 or 2627 })
        {
            await tx.RollbackAsync(ct);
            throw new InvalidOperationException("Este pago ya fue procesado anteriormente.", ex);
        }
        catch
        {
            await tx.RollbackAsync(ct);
            throw;
        }
    }

    private async Task<CuentaEntity?> LockAccountAsync(long id, CancellationToken ct) =>
        await db.Cuentas
            .FromSqlInterpolated($"SELECT * FROM dbo.cuentas WITH (UPDLOCK, ROWLOCK) WHERE id_cuenta = {id}")
            .SingleOrDefaultAsync(ct);

    private static MovimientoEntity CrearMovimiento(long cuentaId, string tipo, decimal importe,
        string descripcion, decimal saldo, DateTime fecha) => new()
    {
        CuentaId = cuentaId,
        Tipo = tipo,
        Valor = importe,
        Fecha = fecha,
        Descripcion = descripcion,
        SaldoResultante = saldo
    };

    private static bool EstaVigente(CodigoQrEntity qr) =>
        qr.Estado == "ACTIVO" && qr.Establecimiento.Estado == "ACTIVO" &&
        (qr.FechaExpiracion is null || qr.FechaExpiracion > DateTime.Now);

    private static CodigoQr ToDomain(CodigoQrEntity x)
    {
        var establecimiento = new Establecimiento(x.Establecimiento.IdEstablecimiento, x.Establecimiento.Nombre,
            x.Establecimiento.Ruc, x.Establecimiento.Direccion, x.Establecimiento.Telefono,
            x.Establecimiento.Correo, x.Establecimiento.CuentaReceptoraId, x.Establecimiento.Estado);
        return new CodigoQr(x.IdQr, x.EstablecimientoId, x.Token, x.Estado, x.FechaExpiracion, establecimiento);
    }
}

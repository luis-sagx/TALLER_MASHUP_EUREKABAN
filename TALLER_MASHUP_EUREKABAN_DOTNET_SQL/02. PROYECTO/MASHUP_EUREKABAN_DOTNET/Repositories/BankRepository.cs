using MashupDotnet.Data;
using MashupDotnet.Data.Entities;
using MashupDotnet.Models;
using Microsoft.EntityFrameworkCore;

namespace MashupDotnet.Repositories;

public sealed class BankRepository(BankDbContext db)
{
    public async Task<Usuario?> BuscarUsuarioAsync(string username, CancellationToken ct = default)
    {
        var user = await db.Usuarios.AsNoTracking()
            .Include(x => x.Cliente)
            .FirstOrDefaultAsync(x => x.Username == username.Trim() && x.Activo, ct);
        return user is null ? null : new Usuario(user.IdUsuario, user.ClienteId, user.Username,
            user.PasswordHash, user.Rol, user.Activo, ToCliente(user.Cliente));
    }

    public async Task<Cliente?> ObtenerClienteAsync(long id, CancellationToken ct = default)
    {
        var cliente = await db.Clientes.AsNoTracking().FirstOrDefaultAsync(x => x.IdCliente == id, ct);
        return cliente is null ? null : ToCliente(cliente);
    }

    public Task<List<Cuenta>> ListarCuentasAsync(long clienteId, CancellationToken ct = default) =>
        db.Cuentas.AsNoTracking()
            .Where(x => x.ClienteId == clienteId)
            .OrderBy(x => x.NumeroCuenta)
            .Select(x => new Cuenta(x.IdCuenta, x.ClienteId, x.NumeroCuenta, x.Tipo, x.Saldo, x.Moneda, x.Estado))
            .ToListAsync(ct);

    public async Task<Cuenta?> ObtenerCuentaClienteAsync(long cuentaId, long clienteId, CancellationToken ct = default)
    {
        var cuenta = await db.Cuentas.AsNoTracking()
            .FirstOrDefaultAsync(x => x.IdCuenta == cuentaId && x.ClienteId == clienteId, ct);
        return cuenta is null ? null : new Cuenta(cuenta.IdCuenta, cuenta.ClienteId, cuenta.NumeroCuenta,
            cuenta.Tipo, cuenta.Saldo, cuenta.Moneda, cuenta.Estado);
    }

    public Task<List<Movimiento>> ListarMovimientosAsync(long clienteId, CancellationToken ct = default) =>
        db.Movimientos.AsNoTracking()
            .Where(x => x.Cuenta.ClienteId == clienteId)
            .OrderByDescending(x => x.Fecha)
            .ThenByDescending(x => x.IdMovimiento)
            .Select(x => new Movimiento(x.IdMovimiento, x.Fecha, x.Cuenta.NumeroCuenta, x.Tipo,
                x.Descripcion, x.Valor, x.SaldoResultante))
            .ToListAsync(ct);

    public async Task OperarCuentaAsync(long cuentaId, long clienteId, decimal monto, bool deposito, CancellationToken ct = default)
    {
        ValidarImporte(monto);
        await using var tx = await db.Database.BeginTransactionAsync(ct);
        try
        {
            // Se conserva el bloqueo de fila de SQL Server para evitar retiros simultáneos sobre saldo obsoleto.
            var cuenta = await db.Cuentas
                .FromSqlInterpolated($"SELECT * FROM dbo.cuentas WITH (UPDLOCK, ROWLOCK) WHERE id_cuenta = {cuentaId} AND id_cliente = {clienteId}")
                .SingleOrDefaultAsync(ct);
            if (cuenta is null) throw new InvalidOperationException("No se encontró una cuenta activa de este cliente.");
            if (cuenta.Estado != "ACTIVA") throw new InvalidOperationException("La cuenta está inactiva.");
            if (!deposito && cuenta.Saldo < monto) throw new InvalidOperationException("Saldo insuficiente.");

            var nuevoSaldo = deposito ? cuenta.Saldo + monto : cuenta.Saldo - monto;
            cuenta.Saldo = nuevoSaldo;
            db.Movimientos.Add(new MovimientoEntity
            {
                CuentaId = cuentaId,
                Tipo = deposito ? "DEPOSITO" : "RETIRO",
                Valor = monto,
                Fecha = DateTime.Now,
                Descripcion = deposito ? "Depósito simulado" : "Retiro simulado",
                SaldoResultante = nuevoSaldo
            });

            await db.SaveChangesAsync(ct);
            await tx.CommitAsync(ct);
        }
        catch
        {
            await tx.RollbackAsync(ct);
            throw;
        }
    }

    public Task<List<CodigoQrView>> ListarCodigosQrVigentesAsync(CancellationToken ct = default) =>
        db.CodigosQr.AsNoTracking()
            .Where(x => x.Estado == "ACTIVO" && x.Establecimiento.Estado == "ACTIVO" &&
                        (x.FechaExpiracion == null || x.FechaExpiracion > DateTime.Now))
            .OrderBy(x => x.Establecimiento.Nombre)
            .Select(x => new CodigoQrView(x.IdQr, x.Token, x.Establecimiento.Nombre, x.Establecimiento.Ruc))
            .ToListAsync(ct);

    public Task<List<Pago>> ListarPagosClienteAsync(long clienteId, CancellationToken ct = default) =>
        ListarPagosAsync(clienteId, null, ct);

    public Task<List<Pago>> ListarTodosPagosAsync(CancellationToken ct = default) =>
        ListarPagosAsync(null, null, ct);

    public async Task<Pago?> BuscarComprobanteAsync(string referencia, long clienteId, bool esAdmin, CancellationToken ct = default)
    {
        var pagos = await ListarPagosAsync(esAdmin ? null : clienteId, referencia, ct);
        return pagos.FirstOrDefault();
    }

    private Task<List<Pago>> ListarPagosAsync(long? clienteId, string? referencia, CancellationToken ct)
    {
        var query = db.Pagos.AsNoTracking().AsQueryable();
        if (clienteId.HasValue) query = query.Where(x => x.ClienteId == clienteId.Value);
        if (referencia is not null) query = query.Where(x => x.Referencia == referencia);

        return query
            .OrderByDescending(x => x.FechaPago ?? x.FechaCreacion)
            .ThenByDescending(x => x.IdPago)
            .Select(x => new Pago(x.IdPago, x.Referencia, x.ClienteId,
                x.Cliente.Nombre + " " + x.Cliente.Apellido, x.CuentaOrigen.NumeroCuenta,
                x.Establecimiento.Nombre, x.Establecimiento.Ruc, x.Importe, x.Moneda,
                x.Estado, x.FechaPago))
            .ToListAsync(ct);
    }

    private static Cliente ToCliente(ClienteEntity x) =>
        new(x.IdCliente, x.Nombre, x.Apellido, x.Identificacion);

    public static void ValidarImporte(decimal monto)
    {
        if (monto <= 0 || monto > 9999999999999.99m || decimal.Round(monto, 2) != monto)
            throw new ArgumentException("Importe inválido");
    }
}

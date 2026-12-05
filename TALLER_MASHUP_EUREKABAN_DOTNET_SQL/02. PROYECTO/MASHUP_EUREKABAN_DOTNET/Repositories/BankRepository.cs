using MashupDotnet.Data;
using MashupDotnet.Models;
using MySqlConnector;

namespace MashupDotnet.Repositories;

public sealed class BankRepository(DbConnectionFactory connections)
{
    public async Task<Usuario?> BuscarUsuarioAsync(string username, CancellationToken ct = default)
    {
        await using var db = connections.Create();
        await db.OpenAsync(ct);
        await using var cmd = new MySqlCommand("""
            SELECT u.id_usuario, u.id_cliente, u.username, u.password_hash, u.rol, u.activo,
                   c.nombre, c.apellido, c.identificacion
            FROM usuarios u JOIN clientes c ON c.id_cliente = u.id_cliente
            WHERE u.username = @username AND u.activo = TRUE LIMIT 1
            """, db);
        cmd.Parameters.AddWithValue("@username", username.Trim());
        await using var r = await cmd.ExecuteReaderAsync(ct);
        if (!await r.ReadAsync(ct)) return null;
        var clienteId = r.GetInt64("id_cliente");
        var cliente = new Cliente(clienteId, r.GetString("nombre"), r.GetString("apellido"), r.GetString("identificacion"));
        return new Usuario(r.GetInt64("id_usuario"), clienteId, r.GetString("username"), r.GetString("password_hash"),
            r.GetString("rol"), r.GetBoolean("activo"), cliente);
    }

    public async Task<Cliente?> ObtenerClienteAsync(long id, CancellationToken ct = default)
    {
        await using var db = connections.Create(); await db.OpenAsync(ct);
        await using var cmd = new MySqlCommand("SELECT id_cliente,nombre,apellido,identificacion FROM clientes WHERE id_cliente=@id", db);
        cmd.Parameters.AddWithValue("@id", id);
        await using var r = await cmd.ExecuteReaderAsync(ct);
        return await r.ReadAsync(ct) ? new Cliente(r.GetInt64("id_cliente"), r.GetString("nombre"), r.GetString("apellido"), r.GetString("identificacion")) : null;
    }

    public async Task<List<Cuenta>> ListarCuentasAsync(long clienteId, CancellationToken ct = default)
    {
        await using var db = connections.Create(); await db.OpenAsync(ct);
        await using var cmd = new MySqlCommand("""
            SELECT id_cuenta,id_cliente,numero_cuenta,tipo,saldo,moneda,estado
            FROM cuentas WHERE id_cliente=@cliente ORDER BY numero_cuenta
            """, db);
        cmd.Parameters.AddWithValue("@cliente", clienteId);
        await using var r = await cmd.ExecuteReaderAsync(ct);
        var result = new List<Cuenta>();
        while (await r.ReadAsync(ct)) result.Add(ReadCuenta(r));
        return result;
    }

    public async Task<Cuenta?> ObtenerCuentaClienteAsync(long cuentaId, long clienteId, CancellationToken ct = default)
    {
        await using var db = connections.Create(); await db.OpenAsync(ct);
        await using var cmd = new MySqlCommand("""
            SELECT id_cuenta,id_cliente,numero_cuenta,tipo,saldo,moneda,estado
            FROM cuentas WHERE id_cuenta=@cuenta AND id_cliente=@cliente LIMIT 1
            """, db);
        cmd.Parameters.AddWithValue("@cuenta", cuentaId); cmd.Parameters.AddWithValue("@cliente", clienteId);
        await using var r = await cmd.ExecuteReaderAsync(ct);
        return await r.ReadAsync(ct) ? ReadCuenta(r) : null;
    }

    public async Task<List<Movimiento>> ListarMovimientosAsync(long clienteId, CancellationToken ct = default)
    {
        await using var db = connections.Create(); await db.OpenAsync(ct);
        await using var cmd = new MySqlCommand("""
            SELECT m.id_movimiento,m.fecha,c.numero_cuenta,m.tipo,m.descripcion,m.valor,m.saldo_resultante
            FROM movimientos m JOIN cuentas c ON c.id_cuenta=m.id_cuenta
            WHERE c.id_cliente=@cliente ORDER BY m.fecha DESC,m.id_movimiento DESC
            """, db);
        cmd.Parameters.AddWithValue("@cliente", clienteId);
        await using var r = await cmd.ExecuteReaderAsync(ct);
        var result = new List<Movimiento>();
        while (await r.ReadAsync(ct)) result.Add(new Movimiento(r.GetInt64("id_movimiento"), r.GetDateTime("fecha"),
            r.GetString("numero_cuenta"), r.GetString("tipo"), r.IsDBNull("descripcion") ? null : r.GetString("descripcion"),
            r.GetDecimal("valor"), r.GetDecimal("saldo_resultante")));
        return result;
    }

    public async Task OperarCuentaAsync(long cuentaId, long clienteId, decimal monto, bool deposito, CancellationToken ct = default)
    {
        ValidarImporte(monto);
        await using var db = connections.Create(); await db.OpenAsync(ct);
        await using var tx = await db.BeginTransactionAsync(ct);
        try
        {
            await using var select = new MySqlCommand("SELECT saldo,estado FROM cuentas WHERE id_cuenta=@cuenta AND id_cliente=@cliente FOR UPDATE", db, (MySqlTransaction)tx);
            select.Parameters.AddWithValue("@cuenta", cuentaId); select.Parameters.AddWithValue("@cliente", clienteId);
            decimal saldo; string estado;
            await using (var r = await select.ExecuteReaderAsync(ct))
            {
                if (!await r.ReadAsync(ct)) throw new InvalidOperationException("No se encontró una cuenta activa de este cliente.");
                saldo = r.GetDecimal("saldo"); estado = r.GetString("estado");
            }
            if (estado != "ACTIVA") throw new InvalidOperationException("La cuenta está inactiva.");
            if (!deposito && saldo < monto) throw new InvalidOperationException("Saldo insuficiente.");
            var nuevoSaldo = deposito ? saldo + monto : saldo - monto;
            await using (var update = new MySqlCommand("UPDATE cuentas SET saldo=@saldo WHERE id_cuenta=@cuenta", db, (MySqlTransaction)tx))
            {
                update.Parameters.AddWithValue("@saldo", nuevoSaldo); update.Parameters.AddWithValue("@cuenta", cuentaId);
                await update.ExecuteNonQueryAsync(ct);
            }
            await using (var insert = new MySqlCommand("""
                INSERT INTO movimientos(id_cuenta,tipo,valor,descripcion,saldo_resultante)
                VALUES(@cuenta,@tipo,@valor,@descripcion,@saldo)
                """, db, (MySqlTransaction)tx))
            {
                insert.Parameters.AddWithValue("@cuenta", cuentaId); insert.Parameters.AddWithValue("@tipo", deposito ? "DEPOSITO" : "RETIRO");
                insert.Parameters.AddWithValue("@valor", monto); insert.Parameters.AddWithValue("@descripcion", deposito ? "Depósito simulado" : "Retiro simulado");
                insert.Parameters.AddWithValue("@saldo", nuevoSaldo); await insert.ExecuteNonQueryAsync(ct);
            }
            await tx.CommitAsync(ct);
        }
        catch { await tx.RollbackAsync(ct); throw; }
    }

    public async Task<List<CodigoQrView>> ListarCodigosQrVigentesAsync(CancellationToken ct = default)
    {
        await using var db = connections.Create(); await db.OpenAsync(ct);
        await using var cmd = new MySqlCommand("""
            SELECT q.id_qr,q.token,e.nombre,e.ruc FROM codigos_qr q
            JOIN establecimientos e ON e.id_establecimiento=q.id_establecimiento
            WHERE q.estado='ACTIVO' AND e.estado='ACTIVO' AND (q.fecha_expiracion IS NULL OR q.fecha_expiracion>CURRENT_TIMESTAMP)
            ORDER BY e.nombre
            """, db);
        await using var r = await cmd.ExecuteReaderAsync(ct);
        var result = new List<CodigoQrView>();
        while (await r.ReadAsync(ct)) result.Add(new CodigoQrView(r.GetInt64("id_qr"), r.GetString("token"), r.GetString("nombre"), r.GetString("ruc")));
        return result;
    }

    public async Task<List<Pago>> ListarPagosClienteAsync(long clienteId, CancellationToken ct = default) =>
        await ListarPagosAsync("WHERE p.id_cliente=@cliente", clienteId, ct);

    public async Task<List<Pago>> ListarTodosPagosAsync(CancellationToken ct = default) => await ListarPagosAsync("", null, ct);

    public async Task<Pago?> BuscarComprobanteAsync(string referencia, long clienteId, bool esAdmin, CancellationToken ct = default)
    {
        var rows = await ListarPagosAsync(esAdmin ? "WHERE p.referencia=@ref" : "WHERE p.referencia=@ref AND p.id_cliente=@cliente", clienteId, ct, referencia);
        return rows.FirstOrDefault();
    }

    private async Task<List<Pago>> ListarPagosAsync(string where, long? clienteId, CancellationToken ct, string? referencia = null)
    {
        await using var db = connections.Create(); await db.OpenAsync(ct);
        await using var cmd = new MySqlCommand($"""
            SELECT p.id_pago,p.referencia,p.id_cliente,CONCAT(c.nombre,' ',c.apellido) AS cliente_nombre,
                   co.numero_cuenta,e.nombre AS establecimiento,e.ruc,p.importe,p.moneda,p.estado,p.fecha_pago
            FROM pagos p JOIN clientes c ON c.id_cliente=p.id_cliente
            JOIN cuentas co ON co.id_cuenta=p.id_cuenta_origen
            JOIN establecimientos e ON e.id_establecimiento=p.id_establecimiento
            {where} ORDER BY COALESCE(p.fecha_pago,p.fecha_creacion) DESC,p.id_pago DESC
            """, db);
        if (clienteId.HasValue) cmd.Parameters.AddWithValue("@cliente", clienteId.Value);
        if (referencia is not null) cmd.Parameters.AddWithValue("@ref", referencia);
        await using var r = await cmd.ExecuteReaderAsync(ct);
        var result = new List<Pago>();
        while (await r.ReadAsync(ct)) result.Add(ReadPago(r));
        return result;
    }

    public static Cuenta ReadCuenta(MySqlDataReader r) => new(r.GetInt64("id_cuenta"), r.GetInt64("id_cliente"),
        r.GetString("numero_cuenta"), r.GetString("tipo"), r.GetDecimal("saldo"), r.GetString("moneda"), r.GetString("estado"));

    public static Pago ReadPago(MySqlDataReader r) => new(r.GetInt64("id_pago"), r.GetString("referencia"), r.GetInt64("id_cliente"),
        r.GetString("cliente_nombre"), r.GetString("numero_cuenta"), r.GetString("establecimiento"), r.GetString("ruc"),
        r.GetDecimal("importe"), r.GetString("moneda"), r.GetString("estado"), r.IsDBNull("fecha_pago") ? null : r.GetDateTime("fecha_pago"));

    public static void ValidarImporte(decimal monto)
    {
        if (monto <= 0 || monto > 9999999999999.99m || decimal.Round(monto, 2) != monto)
            throw new ArgumentException("Importe inválido");
    }
}

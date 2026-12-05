using MashupDotnet.Data;
using MashupDotnet.Models;
using MySqlConnector;
using QRCoder;

namespace MashupDotnet.Repositories;

public sealed class QrRepository(DbConnectionFactory connections)
{
    public async Task<CodigoQr?> BuscarVigenteAsync(string token, CancellationToken ct = default)
    {
        await using var db = connections.Create(); await db.OpenAsync(ct);
        await using var cmd = new MySqlCommand("""
            SELECT q.id_qr,q.id_establecimiento,q.token,q.estado,q.fecha_expiracion,
                   e.nombre,e.ruc,e.direccion,e.telefono,e.correo,e.id_cuenta_receptora,e.estado AS establecimiento_estado
            FROM codigos_qr q JOIN establecimientos e ON e.id_establecimiento=q.id_establecimiento
            WHERE q.token=@token LIMIT 1
            """, db);
        cmd.Parameters.AddWithValue("@token", token);
        await using var r = await cmd.ExecuteReaderAsync(ct);
        if (!await r.ReadAsync(ct)) return null;
        var establecimiento = new Establecimiento(r.GetInt64("id_establecimiento"), r.GetString("nombre"), r.GetString("ruc"),
            r.IsDBNull("direccion") ? null : r.GetString("direccion"), r.IsDBNull("telefono") ? null : r.GetString("telefono"),
            r.IsDBNull("correo") ? null : r.GetString("correo"), r.GetInt64("id_cuenta_receptora"), r.GetString("establecimiento_estado"));
        var qr = new CodigoQr(r.GetInt64("id_qr"), r.GetInt64("id_establecimiento"), r.GetString("token"), r.GetString("estado"),
            r.IsDBNull("fecha_expiracion") ? null : r.GetDateTime("fecha_expiracion"), establecimiento);
        return qr.Estado == "ACTIVO" && establecimiento.Estado == "ACTIVO" && (qr.FechaExpiracion is null || qr.FechaExpiracion > DateTime.Now) ? qr : null;
    }

    public async Task<byte[]?> ObtenerImagenAsync(long qrId, CancellationToken ct = default)
    {
        await using var db = connections.Create(); await db.OpenAsync(ct);
        await using var cmd = new MySqlCommand("SELECT q.token FROM codigos_qr q JOIN establecimientos e ON e.id_establecimiento=q.id_establecimiento WHERE q.id_qr=@id AND q.estado='ACTIVO' AND e.estado='ACTIVO'", db);
        cmd.Parameters.AddWithValue("@id", qrId);
        var token = (string?)await cmd.ExecuteScalarAsync(ct);
        if (token is null) return null;
        using var generator = new QRCodeGenerator();
        using var data = generator.CreateQrCode($"EUREKABANK|PAY|{token}", QRCodeGenerator.ECCLevel.Q);
        var qr = new PngByteQRCode(data);
        return qr.GetGraphic(10);
    }

    public async Task<string> ProcesarPagoAsync(long clienteId, long cuentaOrigenId, string token, decimal importe,
        string claveIdempotencia, CancellationToken ct = default)
    {
        BankRepository.ValidarImporte(importe);
        await using var db = connections.Create(); await db.OpenAsync(ct);
        await using var tx = await db.BeginTransactionAsync(ct);
        try
        {
            await using (var duplicate = new MySqlCommand("SELECT COUNT(*) FROM pagos WHERE clave_idempotencia=@key", db, (MySqlTransaction)tx))
            {
                duplicate.Parameters.AddWithValue("@key", claveIdempotencia);
                if (Convert.ToInt64(await duplicate.ExecuteScalarAsync(ct)) > 0) throw new InvalidOperationException("Este pago ya fue procesado anteriormente.");
            }

            var qr = await GetQrInTransaction(db, (MySqlTransaction)tx, token, ct)
                ?? throw new ArgumentException("El código QR no existe, está inactivo o ha expirado.");
            var cuentaDestinoId = qr.Establecimiento.CuentaReceptoraId;
            if (cuentaOrigenId == cuentaDestinoId) throw new ArgumentException("Las cuentas no pueden ser iguales.");

            // Bloquea en orden ascendente para evitar deadlocks y relee los saldos dentro de la transacción.
            var firstId = Math.Min(cuentaOrigenId, cuentaDestinoId); var secondId = Math.Max(cuentaOrigenId, cuentaDestinoId);
            var first = await LockAccount(db, (MySqlTransaction)tx, firstId, ct);
            var second = await LockAccount(db, (MySqlTransaction)tx, secondId, ct);
            var origen = cuentaOrigenId == firstId ? first : second;
            var destino = cuentaDestinoId == firstId ? first : second;
            if (origen is null || destino is null) throw new ArgumentException("No se encontraron las cuentas.");
            if (origen.Value.ClienteId != clienteId) throw new UnauthorizedAccessException("La cuenta no pertenece al cliente.");
            if (origen.Value.Estado != "ACTIVA" || destino.Value.Estado != "ACTIVA") throw new ArgumentException("Alguna cuenta está inactiva.");
            if (origen.Value.Moneda != destino.Value.Moneda) throw new ArgumentException("Las monedas no coinciden.");
            if (origen.Value.Moneda != "USD") throw new ArgumentException("Moneda no habilitada para este pago.");
            if (origen.Value.Saldo < importe) throw new ArgumentException("Saldo insuficiente.");

            var salida = origen.Value.Saldo - importe; var entrada = destino.Value.Saldo + importe;
            await UpdateSaldo(db, (MySqlTransaction)tx, cuentaOrigenId, salida, ct);
            await UpdateSaldo(db, (MySqlTransaction)tx, cuentaDestinoId, entrada, ct);
            var referencia = "EB-" + Guid.NewGuid();
            await using (var insert = new MySqlCommand("""
                INSERT INTO pagos(referencia,id_cliente,id_cuenta_origen,id_establecimiento,id_qr,importe,moneda,estado,clave_idempotencia,fecha_pago)
                VALUES(@ref,@cliente,@origen,@comercio,@qr,@importe,@moneda,'CONFIRMADO',@key,CURRENT_TIMESTAMP)
                """, db, (MySqlTransaction)tx))
            {
                insert.Parameters.AddWithValue("@ref", referencia); insert.Parameters.AddWithValue("@cliente", clienteId);
                insert.Parameters.AddWithValue("@origen", cuentaOrigenId); insert.Parameters.AddWithValue("@comercio", qr.EstablecimientoId);
                insert.Parameters.AddWithValue("@qr", qr.Id); insert.Parameters.AddWithValue("@importe", importe);
                insert.Parameters.AddWithValue("@moneda", origen.Value.Moneda); insert.Parameters.AddWithValue("@key", claveIdempotencia);
                await insert.ExecuteNonQueryAsync(ct);
            }
            await InsertMovimiento(db, (MySqlTransaction)tx, cuentaOrigenId, "PAGO_QR_SALIDA", importe, $"Pago QR a {qr.Establecimiento.Nombre}", salida, ct);
            await InsertMovimiento(db, (MySqlTransaction)tx, cuentaDestinoId, "PAGO_QR_ENTRADA", importe, $"Pago recibido: {referencia}", entrada, ct);
            await tx.CommitAsync(ct);
            return referencia;
        }
        catch (MySqlException ex) when (ex.Number == 1062)
        {
            await tx.RollbackAsync(ct); throw new InvalidOperationException("Este pago ya fue procesado anteriormente.", ex);
        }
        catch { await tx.RollbackAsync(ct); throw; }
    }

    private static async Task<CodigoQr?> GetQrInTransaction(MySqlConnection db, MySqlTransaction tx, string token, CancellationToken ct)
    {
        await using var cmd = new MySqlCommand("""
            SELECT q.id_qr,q.id_establecimiento,q.token,q.estado,q.fecha_expiracion,
                   e.nombre,e.ruc,e.direccion,e.telefono,e.correo,e.id_cuenta_receptora,e.estado AS establecimiento_estado
            FROM codigos_qr q JOIN establecimientos e ON e.id_establecimiento=q.id_establecimiento
            WHERE q.token=@token FOR UPDATE
            """, db, tx);
        cmd.Parameters.AddWithValue("@token", token);
        await using var r = await cmd.ExecuteReaderAsync(ct);
        if (!await r.ReadAsync(ct)) return null;
        var comercio = new Establecimiento(r.GetInt64("id_establecimiento"), r.GetString("nombre"), r.GetString("ruc"),
            r.IsDBNull("direccion") ? null : r.GetString("direccion"), r.IsDBNull("telefono") ? null : r.GetString("telefono"),
            r.IsDBNull("correo") ? null : r.GetString("correo"), r.GetInt64("id_cuenta_receptora"), r.GetString("establecimiento_estado"));
        var qr = new CodigoQr(r.GetInt64("id_qr"), r.GetInt64("id_establecimiento"), r.GetString("token"), r.GetString("estado"),
            r.IsDBNull("fecha_expiracion") ? null : r.GetDateTime("fecha_expiracion"), comercio);
        return qr.Estado == "ACTIVO" && comercio.Estado == "ACTIVO" && (qr.FechaExpiracion is null || qr.FechaExpiracion > DateTime.Now) ? qr : null;
    }

    private static async Task<(long ClienteId, decimal Saldo, string Moneda, string Estado)?> LockAccount(MySqlConnection db, MySqlTransaction tx, long id, CancellationToken ct)
    {
        await using var cmd = new MySqlCommand("SELECT id_cliente,saldo,moneda,estado FROM cuentas WHERE id_cuenta=@id FOR UPDATE", db, tx);
        cmd.Parameters.AddWithValue("@id", id); await using var r = await cmd.ExecuteReaderAsync(ct);
        return await r.ReadAsync(ct) ? (r.GetInt64("id_cliente"), r.GetDecimal("saldo"), r.GetString("moneda"), r.GetString("estado")) : null;
    }

    private static async Task UpdateSaldo(MySqlConnection db, MySqlTransaction tx, long id, decimal saldo, CancellationToken ct)
    {
        await using var cmd = new MySqlCommand("UPDATE cuentas SET saldo=@saldo WHERE id_cuenta=@id", db, tx);
        cmd.Parameters.AddWithValue("@saldo", saldo); cmd.Parameters.AddWithValue("@id", id); await cmd.ExecuteNonQueryAsync(ct);
    }

    private static async Task InsertMovimiento(MySqlConnection db, MySqlTransaction tx, long cuenta, string tipo, decimal importe,
        string descripcion, decimal saldo, CancellationToken ct)
    {
        await using var cmd = new MySqlCommand("INSERT INTO movimientos(id_cuenta,tipo,valor,descripcion,saldo_resultante) VALUES(@cuenta,@tipo,@valor,@descripcion,@saldo)", db, tx);
        cmd.Parameters.AddWithValue("@cuenta", cuenta); cmd.Parameters.AddWithValue("@tipo", tipo); cmd.Parameters.AddWithValue("@valor", importe);
        cmd.Parameters.AddWithValue("@descripcion", descripcion); cmd.Parameters.AddWithValue("@saldo", saldo); await cmd.ExecuteNonQueryAsync(ct);
    }
}

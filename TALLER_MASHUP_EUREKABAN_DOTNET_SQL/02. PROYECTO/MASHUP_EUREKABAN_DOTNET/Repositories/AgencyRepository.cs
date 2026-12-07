using MashupDotnet.Data;
using MashupDotnet.Models;
using Microsoft.Data.SqlClient;

namespace MashupDotnet.Repositories;

public sealed class AgencyRepository(DbConnectionFactory connections)
{
    public async Task<List<AgenciaDto>> ListarDisponiblesAsync(CancellationToken ct = default)
    {
        await using var db = connections.Create(); await db.OpenAsync(ct);
        await using var cmd = new SqlCommand("""
            SELECT id_agencia,codigo,nombre,direccion,ciudad,provincia,telefono,correo,latitud,longitud,horario,servicios,estado
            FROM agencias WHERE estado='ACTIVA' AND latitud BETWEEN -90 AND 90 AND longitud BETWEEN -180 AND 180
            ORDER BY nombre
            """, db);
        await using var r = await cmd.ExecuteReaderAsync(ct);
        var result = new List<AgenciaDto>();
        while (await r.ReadAsync(ct)) result.Add(new AgenciaDto(r.GetInt64("id_agencia"), r.GetString("codigo"), r.GetString("nombre"),
            r.GetString("direccion"), r.GetString("ciudad"), r.GetString("provincia"), r.IsDBNull("telefono") ? null : r.GetString("telefono"),
            r.IsDBNull("correo") ? null : r.GetString("correo"), r.GetDecimal("latitud"), r.GetDecimal("longitud"),
            r.IsDBNull("horario") ? null : r.GetString("horario"), r.IsDBNull("servicios") ? null : r.GetString("servicios")));
        return result;
    }
}

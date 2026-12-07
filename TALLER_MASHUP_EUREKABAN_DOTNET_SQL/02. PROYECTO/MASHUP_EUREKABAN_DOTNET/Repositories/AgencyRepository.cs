using MashupDotnet.Data;
using MashupDotnet.Models;
using Microsoft.EntityFrameworkCore;

namespace MashupDotnet.Repositories;

public sealed class AgencyRepository(BankDbContext db)
{
    public Task<List<AgenciaDto>> ListarDisponiblesAsync(CancellationToken ct = default) =>
        db.Agencias.AsNoTracking()
            .Where(x => x.Estado == "ACTIVA" && x.Latitud >= -90 && x.Latitud <= 90 &&
                        x.Longitud >= -180 && x.Longitud <= 180)
            .OrderBy(x => x.Nombre)
            .Select(x => new AgenciaDto(x.IdAgencia, x.Codigo, x.Nombre, x.Direccion, x.Ciudad,
                x.Provincia, x.Telefono, x.Correo, x.Latitud, x.Longitud, x.Horario, x.Servicios))
            .ToListAsync(ct);
}

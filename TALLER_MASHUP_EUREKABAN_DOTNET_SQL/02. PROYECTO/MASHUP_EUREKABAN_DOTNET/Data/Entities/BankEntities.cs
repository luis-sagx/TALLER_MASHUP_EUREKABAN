namespace MashupDotnet.Data.Entities;

public sealed class ClienteEntity
{
    public long IdCliente { get; set; }
    public string Identificacion { get; set; } = "";
    public string Nombre { get; set; } = "";
    public string Apellido { get; set; } = "";
    public string Correo { get; set; } = "";
    public string? Telefono { get; set; }
    public DateTime FechaRegistro { get; set; }
    public UsuarioEntity? Usuario { get; set; }
    public ICollection<CuentaEntity> Cuentas { get; set; } = new List<CuentaEntity>();
    public ICollection<PagoEntity> Pagos { get; set; } = new List<PagoEntity>();
}

public sealed class UsuarioEntity
{
    public long IdUsuario { get; set; }
    public long ClienteId { get; set; }
    public string Username { get; set; } = "";
    public string PasswordHash { get; set; } = "";
    public string Rol { get; set; } = "CLIENTE";
    public bool Activo { get; set; } = true;
    public ClienteEntity Cliente { get; set; } = null!;
}

public sealed class CuentaEntity
{
    public long IdCuenta { get; set; }
    public long ClienteId { get; set; }
    public string NumeroCuenta { get; set; } = "";
    public string Tipo { get; set; } = "";
    public decimal Saldo { get; set; }
    public string Moneda { get; set; } = "USD";
    public string Estado { get; set; } = "ACTIVA";
    public ClienteEntity Cliente { get; set; } = null!;
    public ICollection<MovimientoEntity> Movimientos { get; set; } = new List<MovimientoEntity>();
    public EstablecimientoEntity? EstablecimientoReceptor { get; set; }
    public ICollection<PagoEntity> PagosOrigen { get; set; } = new List<PagoEntity>();
}

public sealed class MovimientoEntity
{
    public long IdMovimiento { get; set; }
    public long CuentaId { get; set; }
    public string Tipo { get; set; } = "";
    public decimal Valor { get; set; }
    public DateTime Fecha { get; set; }
    public string? Descripcion { get; set; }
    public decimal SaldoResultante { get; set; }
    public CuentaEntity Cuenta { get; set; } = null!;
}

public sealed class EstablecimientoEntity
{
    public long IdEstablecimiento { get; set; }
    public string Nombre { get; set; } = "";
    public string Ruc { get; set; } = "";
    public string? Direccion { get; set; }
    public string? Telefono { get; set; }
    public string? Correo { get; set; }
    public long CuentaReceptoraId { get; set; }
    public string Estado { get; set; } = "ACTIVO";
    public DateTime FechaRegistro { get; set; }
    public CuentaEntity CuentaReceptora { get; set; } = null!;
    public ICollection<CodigoQrEntity> CodigosQr { get; set; } = new List<CodigoQrEntity>();
    public ICollection<PagoEntity> Pagos { get; set; } = new List<PagoEntity>();
}

public sealed class CodigoQrEntity
{
    public long IdQr { get; set; }
    public long EstablecimientoId { get; set; }
    public string Token { get; set; } = "";
    public string Estado { get; set; } = "ACTIVO";
    public DateTime FechaCreacion { get; set; }
    public DateTime? FechaExpiracion { get; set; }
    public EstablecimientoEntity Establecimiento { get; set; } = null!;
    public ICollection<PagoEntity> Pagos { get; set; } = new List<PagoEntity>();
}

public sealed class PagoEntity
{
    public long IdPago { get; set; }
    public string Referencia { get; set; } = "";
    public long ClienteId { get; set; }
    public long CuentaOrigenId { get; set; }
    public long EstablecimientoId { get; set; }
    public long QrId { get; set; }
    public decimal Importe { get; set; }
    public string Moneda { get; set; } = "USD";
    public string Estado { get; set; } = "PENDIENTE";
    public string ClaveIdempotencia { get; set; } = "";
    public DateTime? FechaPago { get; set; }
    public DateTime FechaCreacion { get; set; }
    public ClienteEntity Cliente { get; set; } = null!;
    public CuentaEntity CuentaOrigen { get; set; } = null!;
    public EstablecimientoEntity Establecimiento { get; set; } = null!;
    public CodigoQrEntity CodigoQr { get; set; } = null!;
}

public sealed class AgenciaEntity
{
    public long IdAgencia { get; set; }
    public string Codigo { get; set; } = "";
    public string Nombre { get; set; } = "";
    public string Direccion { get; set; } = "";
    public string Ciudad { get; set; } = "";
    public string Provincia { get; set; } = "";
    public string? Telefono { get; set; }
    public string? Correo { get; set; }
    public decimal Latitud { get; set; }
    public decimal Longitud { get; set; }
    public string? Horario { get; set; }
    public string? Servicios { get; set; }
    public string Estado { get; set; } = "ACTIVA";
    public DateTime FechaRegistro { get; set; }
}

namespace MashupDotnet.Models;

public sealed record Cliente(long Id, string Nombre, string Apellido, string Identificacion = "")
{
    public string NombreCompleto => $"{Nombre} {Apellido}".Trim();
}

public sealed record Usuario(long Id, long ClienteId, string Username, string PasswordHash, string Rol, bool Activo, Cliente Cliente);

public sealed record Cuenta(long Id, long ClienteId, string NumeroCuenta, string Tipo, decimal Saldo, string Moneda, string Estado);

public sealed record Movimiento(long Id, DateTime Fecha, string NumeroCuenta, string Tipo, string? Descripcion, decimal Valor, decimal SaldoResultante);

public sealed record Establecimiento(long Id, string Nombre, string Ruc, string? Direccion, string? Telefono, string? Correo, long CuentaReceptoraId, string Estado);

public sealed record CodigoQr(long Id, long EstablecimientoId, string Token, string Estado, DateTime? FechaExpiracion, Establecimiento Establecimiento);
public sealed record CodigoQrView(long Id, string Token, string NombreEstablecimiento, string Ruc);

public sealed record Pago(long Id, string Referencia, long ClienteId, string ClienteNombre, string NumeroCuentaOrigen,
    string NombreEstablecimiento, string Ruc, decimal Importe, string Moneda, string Estado, DateTime? FechaPago);

public sealed record AgenciaDto(long IdAgencia, string Codigo, string Nombre, string Direccion, string Ciudad, string Provincia,
    string? Telefono, string? Correo, decimal Latitud, decimal Longitud, string? Horario, string? Servicios);

public sealed record ResultadoConversion(decimal ImporteOriginal, string MonedaOrigen, decimal ImporteConvertido,
    string MonedaDestino, decimal Tasa, DateOnly FechaTasa);

public sealed record OperacionResultado(string? Resultado, IReadOnlyList<Cuenta> Cuentas);
public sealed record DashboardViewModel(Cliente Cliente, IReadOnlyList<Cuenta> Cuentas, IReadOnlyList<CodigoQrView> CodigosQr, bool EsAdmin);
public sealed record ConversionViewModel(IReadOnlyList<Cuenta> Cuentas, IReadOnlyList<string> Monedas,
    long? CuentaSeleccionada = null, ResultadoConversion? Resultado = null, string? Error = null);
public sealed record ConfirmarPagoViewModel(Establecimiento Establecimiento, string Token, string ClaveIdempotencia, IReadOnlyList<Cuenta> Cuentas);
public sealed record AdminPagosViewModel(IReadOnlyList<Pago> Pagos, decimal TotalRecibido, long ClientesDistintos);

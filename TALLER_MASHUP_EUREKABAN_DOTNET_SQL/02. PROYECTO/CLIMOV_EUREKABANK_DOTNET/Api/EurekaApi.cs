using System.Net;
using System.Net.Http.Json;
using System.Reflection;
using System.Text.Json;

namespace ClimovEurekaBank.Api;

public sealed record Usuario(string Nombre, string Username, string Rol)
{
    public bool EsAdmin => Rol == "ADMIN";
}

public sealed record Cuenta(long Id, string NumeroCuenta, string Tipo, decimal Saldo, string Moneda, string Estado)
{
    public bool Activa => Estado == "ACTIVA";
}

public sealed record Movimiento(long Id, string? Fecha, string NumeroCuenta, string Tipo, string? Descripcion, decimal Valor, decimal SaldoResultante);

public sealed record Conversion(decimal ImporteOriginal, string MonedaOrigen, decimal ImporteConvertido, string MonedaDestino, decimal Tasa, string FechaTasa);

public sealed record Establecimiento(string Nombre, string Ruc, string? Direccion);

/// <summary>Código QR vigente de un comercio (solo ADMIN); Imagen = PNG en Base64.</summary>
public sealed record CodigoQr(long Id, string Token, Establecimiento Establecimiento, string Imagen);

/// <summary>QR validado por el servidor, con la clave de idempotencia para confirmar el pago.</summary>
public sealed record QrValidado(string Token, string ClaveIdempotencia, Establecimiento Establecimiento);

public sealed record Pago(string Referencia, string? Cliente, string? NumeroCuenta, string Establecimiento, string Ruc,
    decimal Importe, string Moneda, string Estado, string? Fecha);

/// <summary>Error devuelto por la API ({"error": "..."}) o de conexión (Codigo = 0).</summary>
public sealed class ApiException(string mensaje, int codigo) : Exception(mensaje)
{
    public int Codigo { get; } = codigo;
    public bool SesionExpirada => Codigo == 401;
}

/// <summary>
/// Cliente de la API REST /api/movil del servidor EurekaBank .NET (ASP.NET Core + SQL Server en AWS RDS).
/// La sesión es la misma que la web: la cookie .EurekaBank.Session se guarda en el CookieContainer.
/// </summary>
public static class EurekaApi
{
    private static readonly JsonSerializerOptions Json = new(JsonSerializerDefaults.Web);
    private static readonly CookieContainer Cookies = new();
    private static readonly HttpClient Http = new(new HttpClientHandler { CookieContainer = Cookies, UseCookies = true })
    {
        Timeout = TimeSpan.FromSeconds(30)
    };

    // URL fijada al compilar con -p:ServerUrl=...; si no, 10.0.2.2 (el PC visto desde el emulador Android).
    private static readonly string? ServerUrl = typeof(EurekaApi).Assembly
        .GetCustomAttributes<AssemblyMetadataAttribute>()
        .FirstOrDefault(a => a.Key == "ServerUrl")?.Value?.TrimEnd('/');

    /// <summary>URL base del servidor terminada en "/", por ejemplo http://10.0.2.2:5288/</summary>
    public static string UrlBase { get; } = (string.IsNullOrEmpty(ServerUrl) ? "http://10.0.2.2:5288" : ServerUrl) + "/";
    public static string UrlAgencias => UrlBase + "api/agencias";
    private static string Raiz => UrlBase + "api/movil/";

    public static Usuario? Usuario { get; private set; }

    /// <summary>Último pago confirmado, para mostrar el comprobante.</summary>
    public static Pago? UltimoPago { get; private set; }

    static EurekaApi()
    {
        Http.DefaultRequestHeaders.Add("X-EurekaBank-Client", "movil");
        Http.DefaultRequestHeaders.Add("ngrok-skip-browser-warning", "true");   // túnel ngrok gratuito: evita su página de aviso
        Http.DefaultRequestHeaders.Accept.ParseAdd("application/json");
    }

    // ---------------------------------------------------------------- endpoints

    public static async Task<Usuario> Login(string username, string password) =>
        Usuario = await Llamar<Usuario>(HttpMethod.Post, "login", new { username, password });

    public static async Task Logout()
    {
        try { await Llamar<object>(HttpMethod.Post, "logout"); } catch (ApiException) { }
        Usuario = null;
        foreach (Cookie c in Cookies.GetAllCookies()) c.Expired = true;
    }

    public static Task<List<Cuenta>> Cuentas() => Llamar<List<Cuenta>>(HttpMethod.Get, "cuentas");

    public static Task<List<Movimiento>> Movimientos() => Llamar<List<Movimiento>>(HttpMethod.Get, "movimientos");

    public static async Task<string> Operar(long cuentaId, bool deposito, decimal monto)
    {
        var r = await Llamar<JsonElement>(HttpMethod.Post, "operacion", new { cuentaId, tipo = deposito ? "DEPOSITO" : "RETIRO", monto });
        return r.GetProperty("mensaje").GetString() ?? "Operación registrada.";
    }

    public static Task<List<string>> Monedas() => Llamar<List<string>>(HttpMethod.Get, "monedas");

    public static Task<Conversion> Convertir(long cuentaId, string moneda) =>
        Llamar<Conversion>(HttpMethod.Get, $"conversion?cuentaId={cuentaId}&moneda={Uri.EscapeDataString(moneda)}");

    /// <summary>Envía el texto leído del QR (EUREKABANK|PAY|token, enlace o token) para validarlo.</summary>
    public static Task<QrValidado> ValidarQr(string contenido) =>
        Llamar<QrValidado>(HttpMethod.Get, "qr?contenido=" + Uri.EscapeDataString(contenido));

    public static async Task<Pago> Pagar(QrValidado qr, long cuentaId, decimal importe) =>
        UltimoPago = await Llamar<Pago>(HttpMethod.Post, "pagos",
            new { token = qr.Token, cuentaId, importe, claveIdempotencia = qr.ClaveIdempotencia });

    public static Task<List<Pago>> Pagos() => Llamar<List<Pago>>(HttpMethod.Get, "pagos");

    /// <summary>Códigos QR de los comercios para mostrarlos al cliente (solo ADMIN).</summary>
    public static Task<List<CodigoQr>> CodigosQr() => Llamar<List<CodigoQr>>(HttpMethod.Get, "qr/codigos");

    // ---------------------------------------------------------------- HTTP

    private static async Task<T> Llamar<T>(HttpMethod metodo, string ruta, object? cuerpo = null)
    {
        using var peticion = new HttpRequestMessage(metodo, Raiz + ruta);
        if (metodo == HttpMethod.Post) peticion.Content = JsonContent.Create(cuerpo ?? new { }, options: Json);
        HttpResponseMessage respuesta;
        try { respuesta = await Http.SendAsync(peticion); }
        catch (Exception e) when (e is HttpRequestException or TaskCanceledException)
        {
            throw new ApiException($"No se pudo conectar con el servidor EurekaBank ({UrlBase}). Verifica que la aplicación web esté ejecutándose.", 0);
        }
        using (respuesta)
        {
            if (!respuesta.IsSuccessStatusCode) throw new ApiException(await MensajeError(respuesta), (int)respuesta.StatusCode);
            if (respuesta.StatusCode == HttpStatusCode.NoContent) return default!;
            return await respuesta.Content.ReadFromJsonAsync<T>(Json)
                ?? throw new ApiException("El servidor devolvió una respuesta vacía.", (int)respuesta.StatusCode);
        }
    }

    private static async Task<string> MensajeError(HttpResponseMessage r)
    {
        try
        {
            using var doc = JsonDocument.Parse(await r.Content.ReadAsStringAsync());
            if (doc.RootElement.TryGetProperty("error", out var e) && e.GetString() is { } m) return m;
        }
        catch (JsonException) { }
        return $"El servidor respondió con un error (HTTP {(int)r.StatusCode}).";
    }
}

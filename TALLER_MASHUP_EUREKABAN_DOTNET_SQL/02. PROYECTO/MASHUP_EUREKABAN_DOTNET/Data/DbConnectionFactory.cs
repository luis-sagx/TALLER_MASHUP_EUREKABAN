using Microsoft.Data.SqlClient;
using System.Text;

namespace MashupDotnet.Data;

public sealed class DbConnectionFactory
{
    private readonly IConfiguration _configuration;
    private readonly Dictionary<string, string> _dotenv;

    public DbConnectionFactory(IConfiguration configuration, IWebHostEnvironment environment)
    {
        _configuration = configuration;
        _dotenv = LoadDotEnv(environment.ContentRootPath);
    }

    public SqlConnection Create()
    {
        var configured = _configuration.GetConnectionString("EurekaBank") ?? Value("EUREKA_DB_CONNECTION");
        if (!string.IsNullOrWhiteSpace(configured)) return new SqlConnection(configured);

        // 2) Variables EUREKA_DB_* del proceso o del archivo .env.
        var host = Value("EUREKA_DB_HOST");
        if (string.IsNullOrWhiteSpace(host))
            throw new InvalidOperationException("No se encontró configuración de SQL Server. Configure ConnectionStrings:EurekaBank o EUREKA_DB_HOST, EUREKA_DB_PORT, EUREKA_DB_NAME, EUREKA_DB_USER y EUREKA_DB_PASSWORD en el entorno o en .env.");

        var port = uint.TryParse(Value("EUREKA_DB_PORT"), out var parsedPort) ? parsedPort : 1433;
        var builder = new SqlConnectionStringBuilder
        {
            DataSource = $"{host},{port}",
            InitialCatalog = Value("EUREKA_DB_NAME") ?? "eurekabank_db",
            UserID = Value("EUREKA_DB_USER") ?? string.Empty,
            Password = Value("EUREKA_DB_PASSWORD") ?? string.Empty,
            Encrypt = true,
            TrustServerCertificate = false,
            ConnectTimeout = 15,
            PersistSecurityInfo = false
        };
        return new SqlConnection(builder.ConnectionString);
    }

    // El .env del proyecto tiene prioridad: las variables EUREKA_DB_* de Windows pueden venir
    // del proyecto Java (MySQL) y apuntar a otra base con otro usuario.
    private string? Value(string key) =>
        _dotenv.GetValueOrDefault(key) is { Length: > 0 } value ? value : Environment.GetEnvironmentVariable(key);

    private static Dictionary<string, string> LoadDotEnv(string contentRoot)
    {
        var candidates = new List<string>();
        var configuredPath = Environment.GetEnvironmentVariable("EUREKA_ENV_FILE");
        if (!string.IsNullOrWhiteSpace(configuredPath))
            candidates.Add(Path.IsPathRooted(configuredPath) ? configuredPath : Path.Combine(contentRoot, configuredPath));
        candidates.Add(Path.Combine(contentRoot, ".env"));
        candidates.Add(Path.Combine(Environment.CurrentDirectory, ".env"));

        foreach (var path in candidates.Distinct(StringComparer.OrdinalIgnoreCase))
        {
            if (!File.Exists(path)) continue;
            try { return ParseDotEnv(File.ReadAllLines(path, Encoding.UTF8)); }
            catch (IOException) { }
            catch (UnauthorizedAccessException) { }
        }
        return new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase);
    }

    private static Dictionary<string, string> ParseDotEnv(IEnumerable<string> lines)
    {
        var values = new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase);
        foreach (var original in lines)
        {
            var line = original.Trim().TrimStart('﻿');
            if (line.Length == 0 || line.StartsWith('#')) continue;
            if (line.StartsWith("export ", StringComparison.Ordinal)) line = line[7..].TrimStart();
            var separator = line.IndexOf('=');
            if (separator <= 0) continue;
            var key = line[..separator].Trim();
            var value = line[(separator + 1)..].Trim();
            if (value.Length >= 2 && ((value[0] == '"' && value[^1] == '"') || (value[0] == '\'' && value[^1] == '\'')))
                value = value[1..^1];
            values[key] = value;
        }
        return values;
    }
}

using MySqlConnector;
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

    public MySqlConnection Create()
    {
        var direct = _configuration.GetConnectionString("EurekaBank");
        if (!string.IsNullOrWhiteSpace(direct)) return new MySqlConnection(direct);

        // Reuses the Java variables from the process environment or its .env file.
        var jdbc = Value("EUREKA_DB_URL");
        if (!string.IsNullOrWhiteSpace(jdbc))
        {
            var address = jdbc.StartsWith("jdbc:", StringComparison.OrdinalIgnoreCase) ? jdbc[5..] : jdbc;
            var uri = new Uri(address);
            var builder = new MySqlConnectionStringBuilder
            {
                Server = uri.Host,
                Port = uri.IsDefaultPort ? 3306u : (uint)uri.Port,
                Database = uri.AbsolutePath.Trim('/'),
                UserID = Value("EUREKA_DB_USER") ?? string.Empty,
                Password = Value("EUREKA_DB_PASSWORD") ?? string.Empty,
                SslMode = MySqlSslMode.Preferred,
                ConnectionTimeout = 10,
                DefaultCommandTimeout = 15
            };
            return new MySqlConnection(builder.ConnectionString);
        }

        var host = Value("EUREKA_DB_HOST");
        if (!string.IsNullOrWhiteSpace(host))
        {
            var builder = new MySqlConnectionStringBuilder
            {
                Server = host,
                Port = uint.TryParse(Value("EUREKA_DB_PORT"), out var port) ? port : 3306,
                Database = Value("EUREKA_DB_NAME") ?? "eurekabank_db",
                UserID = Value("EUREKA_DB_USER") ?? string.Empty,
                Password = Value("EUREKA_DB_PASSWORD") ?? string.Empty,
                SslMode = MySqlSslMode.Preferred,
                ConnectionTimeout = 10,
                DefaultCommandTimeout = 15
            };
            return new MySqlConnection(builder.ConnectionString);
        }

        throw new InvalidOperationException("No se encontró configuración de MySQL. Configure ConnectionStrings:EurekaBank, las variables EUREKA_DB_* o un archivo .env con EUREKA_DB_URL, EUREKA_DB_USER y EUREKA_DB_PASSWORD.");
    }

    private string? Value(string key) =>
        Environment.GetEnvironmentVariable(key) is { Length: > 0 } value ? value : _dotenv.GetValueOrDefault(key);

    private static Dictionary<string, string> LoadDotEnv(string contentRoot)
    {
        var candidates = new List<string>();
        var configuredPath = Environment.GetEnvironmentVariable("EUREKA_ENV_FILE");
        if (!string.IsNullOrWhiteSpace(configuredPath))
            candidates.Add(Path.IsPathRooted(configuredPath) ? configuredPath : Path.Combine(contentRoot, configuredPath));
        candidates.Add(Path.Combine(contentRoot, ".env"));
        candidates.Add(Path.GetFullPath(Path.Combine(contentRoot, "..", "EUREKABANK", ".env")));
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
            var line = original.Trim().TrimStart('\uFEFF');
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

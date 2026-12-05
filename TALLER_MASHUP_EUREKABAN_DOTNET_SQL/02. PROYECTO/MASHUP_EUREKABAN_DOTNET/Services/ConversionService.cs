using System.Net.Http.Json;
using System.Text.Json.Serialization;
using MashupDotnet.Models;

namespace MashupDotnet.Services;

public sealed class ConversionService(HttpClient http)
{
    public async Task<ResultadoConversion> ConvertirAsync(decimal importe, string origen, string destino, CancellationToken ct = default)
    {
        origen = ValidarMoneda(origen); destino = ValidarMoneda(destino);
        if (importe < 0) throw new ArgumentException("El importe de la cuenta no es válido.");
        if (origen == destino) return new ResultadoConversion(importe, origen, importe, destino, 1m, DateOnly.FromDateTime(DateTime.Today));
        using var response = await http.GetAsync($"https://api.frankfurter.dev/v1/latest?base={Uri.EscapeDataString(origen)}&symbols={Uri.EscapeDataString(destino)}", ct);
        if (!response.IsSuccessStatusCode) throw new InvalidOperationException("Frankfurter no está disponible.");
        var result = await response.Content.ReadFromJsonAsync<FrankfurterRate>(cancellationToken: ct);
        if (result?.Rates is null || !result.Rates.TryGetValue(destino, out var rate)) throw new InvalidOperationException("No se recibió una tasa para esa moneda.");
        return new ResultadoConversion(importe, origen, decimal.Round(importe * rate, 2, MidpointRounding.AwayFromZero), destino, rate, result.Date);
    }

    private static string ValidarMoneda(string? value)
    {
        var code = value?.Trim().ToUpperInvariant();
        if (code is not ("USD" or "EUR" or "GBP" or "CAD" or "JPY" or "CHF" or "AUD"))
            throw new ArgumentException("Seleccione un código de moneda válido de tres letras.");
        return code;
    }

    private sealed class FrankfurterRate
    {
        [JsonPropertyName("date")] public DateOnly Date { get; set; }
        [JsonPropertyName("rates")] public Dictionary<string, decimal>? Rates { get; set; }
    }
}

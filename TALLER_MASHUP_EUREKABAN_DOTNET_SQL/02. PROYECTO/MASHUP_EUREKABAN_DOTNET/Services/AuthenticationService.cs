using MashupDotnet.Models;
using MashupDotnet.Repositories;

namespace MashupDotnet.Services;

public sealed class AuthenticationService(BankRepository bank)
{
    public async Task<Usuario?> AutenticarAsync(string username, string password, CancellationToken ct = default)
    {
        if (string.IsNullOrWhiteSpace(username) || string.IsNullOrEmpty(password)) return null;
        var user = await bank.BuscarUsuarioAsync(username, ct);
        if (user is null) return null;
        try { return BCrypt.Net.BCrypt.Verify(password, user.PasswordHash) ? user : null; }
        catch (BCrypt.Net.SaltParseException) { return null; }
    }
}

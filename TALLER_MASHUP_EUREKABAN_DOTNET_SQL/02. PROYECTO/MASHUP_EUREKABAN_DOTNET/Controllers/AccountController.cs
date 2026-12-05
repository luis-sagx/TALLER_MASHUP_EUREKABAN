using MashupDotnet.Services;
using Microsoft.AspNetCore.Mvc;

namespace MashupDotnet.Controllers;

[Route("")]
public sealed class AccountController(AuthenticationService authentication) : Controller
{
    [HttpGet("login")]
    public IActionResult Login() => HttpContext.Session.GetString("clienteId") is not null ? Redirect("/dashboard") : View();

    [HttpPost("login")]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Login(string username, string password, CancellationToken ct)
    {
        var user = await authentication.AutenticarAsync(username, password, ct);
        if (user is null) { ViewData["LoginError"] = "Usuario o contraseña incorrectos."; return View(); }
        HttpContext.Session.Clear();
        HttpContext.Session.SetString("clienteId", user.ClienteId.ToString());
        HttpContext.Session.SetString("username", user.Username);
        HttpContext.Session.SetString("rol", user.Rol);
        return Redirect("/dashboard");
    }

    [HttpPost("logout")]
    [ValidateAntiForgeryToken]
    public IActionResult Logout() { HttpContext.Session.Clear(); return Redirect("/login"); }
}

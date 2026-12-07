using MashupDotnet.Services;
using Microsoft.AspNetCore.Mvc;

namespace MashupDotnet.Controllers;

[Route("")]
public sealed class AccountController(AuthenticationService authentication) : Controller
{
    [HttpGet("login")]
    public IActionResult Login(string? returnUrl)
    {
        if (HttpContext.Session.GetString("clienteId") is not null)
            return Redirect(Url.IsLocalUrl(returnUrl) ? returnUrl! : "/dashboard");
        ViewData["ReturnUrl"] = Url.IsLocalUrl(returnUrl) ? returnUrl : string.Empty;
        return View();
    }

    [HttpPost("login")]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Login(string username, string password, string? returnUrl, CancellationToken ct)
    {
        var user = await authentication.AutenticarAsync(username, password, ct);
        if (user is null)
        {
            ViewData["LoginError"] = "Usuario o contraseña incorrectos.";
            ViewData["ReturnUrl"] = Url.IsLocalUrl(returnUrl) ? returnUrl : string.Empty;
            return View();
        }
        HttpContext.Session.Clear();
        HttpContext.Session.SetString("clienteId", user.ClienteId.ToString());
        HttpContext.Session.SetString("username", user.Username);
        HttpContext.Session.SetString("rol", user.Rol);
        return Redirect(Url.IsLocalUrl(returnUrl) ? returnUrl! : "/dashboard");
    }

    [HttpPost("logout")]
    [ValidateAntiForgeryToken]
    public IActionResult Logout() { HttpContext.Session.Clear(); return Redirect("/login"); }
}

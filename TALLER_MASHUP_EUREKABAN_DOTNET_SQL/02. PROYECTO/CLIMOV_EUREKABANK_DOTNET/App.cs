using ClimovEurekaBank.Paginas;

namespace ClimovEurekaBank;

/// <summary>Cliente móvil (CLIMOV) del Mashup EurekaBank — servidor ASP.NET Core + SQL Server en AWS.</summary>
public sealed class App : Application
{
    protected override Window CreateWindow(IActivationState? activationState) =>
        new(Ui.Navegacion(new LoginPage())) { Title = "EurekaBank" };

    /// <summary>Vuelve al login (sesión cerrada o expirada).</summary>
    public static void IrAlLogin()
    {
        var ventana = Current?.Windows.FirstOrDefault();
        if (ventana is not null) ventana.Page = Ui.Navegacion(new LoginPage());
    }
}

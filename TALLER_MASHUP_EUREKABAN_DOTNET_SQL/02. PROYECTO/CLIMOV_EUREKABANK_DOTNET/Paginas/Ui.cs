using System.Globalization;
using ClimovEurekaBank.Api;
using Microsoft.Maui.Controls.Shapes;

namespace ClimovEurekaBank.Paginas;

/// <summary>Colores (los de la web EurekaBank, estilos.css) y controles reutilizables.</summary>
public static class Ui
{
    public static readonly Color Tinta = Color.FromArgb("#16261F");
    public static readonly Color Gris = Color.FromArgb("#68766F");
    public static readonly Color Verde = Color.FromArgb("#0E805B");
    public static readonly Color VerdeOscuro = Color.FromArgb("#086646");
    public static readonly Color Menta = Color.FromArgb("#E7F4EE");
    public static readonly Color Linea = Color.FromArgb("#E1E9E4");
    public static readonly Color Fondo = Color.FromArgb("#F5F8F6");
    public static readonly Color Rojo = Color.FromArgb("#A33B32");
    public static readonly Color RojoClaro = Color.FromArgb("#FFF0EE");

    private static readonly CultureInfo Ecuador = CultureInfo.GetCultureInfo("es-EC");

    public static NavigationPage Navegacion(Page raiz) =>
        new(raiz) { BarBackgroundColor = Verde, BarTextColor = Colors.White };

    /// <summary>2500 USD → "$ 2.500,00"; otras monedas → "2.300,98 EUR".</summary>
    public static string Dinero(decimal valor, string moneda) =>
        moneda == "USD" ? "$ " + valor.ToString("N2", Ecuador) : $"{valor.ToString("N2", Ecuador)} {moneda}";

    public static Label Texto(string texto, double tamano = 15, bool negrita = false, Color? color = null) => new()
    {
        Text = texto, FontSize = tamano, TextColor = color ?? Tinta,
        FontAttributes = negrita ? FontAttributes.Bold : FontAttributes.None, LineBreakMode = LineBreakMode.WordWrap
    };

    public static Label Seccion(string texto) =>
        new() { Text = texto.ToUpperInvariant(), FontSize = 12, FontAttributes = FontAttributes.Bold, TextColor = Verde, Margin = new Thickness(0, 6, 0, 0) };

    public static Border Tarjeta(params View[] contenido)
    {
        var pila = new VerticalStackLayout { Spacing = 6 };
        foreach (var v in contenido) pila.Children.Add(v);
        return new Border
        {
            BackgroundColor = Colors.White, Stroke = Linea, StrokeThickness = 1, Padding = 16,
            StrokeShape = new RoundRectangle { CornerRadius = 16 }, Content = pila
        };
    }

    public static Border Aviso(string texto, bool error = false) => new()
    {
        BackgroundColor = error ? RojoClaro : Menta, StrokeThickness = 0, Padding = 12,
        StrokeShape = new RoundRectangle { CornerRadius = 10 },
        Content = Texto(texto, 14, color: error ? Rojo : VerdeOscuro)
    };

    /// <summary>Fila "etiqueta ........ valor".</summary>
    public static Grid Fila(string etiqueta, string valor, bool destacado = false)
    {
        var g = new Grid { ColumnDefinitions = { new ColumnDefinition(GridLength.Auto), new ColumnDefinition(GridLength.Star) }, ColumnSpacing = 10 };
        g.Add(Texto(etiqueta, 14, color: Gris), 0);
        g.Add(new Label
        {
            Text = valor, FontSize = 14, HorizontalTextAlignment = TextAlignment.End,
            FontAttributes = destacado ? FontAttributes.Bold : FontAttributes.None, TextColor = destacado ? Verde : Tinta
        }, 1);
        return g;
    }

    public static Button Boton(string texto, bool primario = true) => new()
    {
        Text = texto, CornerRadius = 10, HeightRequest = 50, FontAttributes = FontAttributes.Bold,
        BackgroundColor = primario ? Verde : Colors.White, TextColor = primario ? Colors.White : Verde,
        BorderColor = Verde, BorderWidth = primario ? 0 : 1
    };

    public static Border Campo(Entry entrada)
    {
        entrada.TextColor = Tinta;
        entrada.PlaceholderColor = Gris;
        entrada.BackgroundColor = Colors.Transparent;
        entrada.HeightRequest = 50;
        return new Border
        {
            Stroke = Color.FromArgb("#CCD8D0"), StrokeThickness = 1, BackgroundColor = Colors.White,
            StrokeShape = new RoundRectangle { CornerRadius = 10 }, Padding = new Thickness(12, 0), Content = entrada
        };
    }

    public static Picker Selector(string titulo) => new() { Title = titulo, TextColor = Tinta, TitleColor = Gris, BackgroundColor = Colors.White };

    /// <summary>Convierte el texto ingresado en un importe válido (mayor que cero, hasta dos decimales).</summary>
    public static bool LeerImporte(string? texto, out decimal valor) =>
        decimal.TryParse(texto?.Trim().Replace(',', '.'), NumberStyles.Number, CultureInfo.InvariantCulture, out valor)
        && valor > 0 && decimal.Round(valor, 2) == valor;

    public static View DetallePago(Pago p)
    {
        var vistas = new List<View>
        {
            Seccion("Comprobante electrónico"),
            Texto(Dinero(p.Importe, p.Moneda), 26, true),
            Fila("Comercio", p.Establecimiento),
            Fila("RUC", p.Ruc)
        };
        if (p.Cliente is not null) vistas.Add(Fila("Cliente", p.Cliente));
        if (p.NumeroCuenta is not null) vistas.Add(Fila("Cuenta de origen", p.NumeroCuenta));
        vistas.Add(Fila("Fecha", p.Fecha ?? ""));
        vistas.Add(Fila("Estado", p.Estado, destacado: true));
        vistas.Add(Texto("Referencia: " + p.Referencia, 12, color: Gris));
        return Tarjeta([.. vistas]);
    }
}

/// <summary>
/// Página con carga asíncrona: muestra un indicador, luego el contenido o el error con "Reintentar".
/// Si la sesión expiró (HTTP 401) vuelve al login.
/// </summary>
public abstract class PaginaBase : ContentPage
{
    protected PaginaBase(string titulo)
    {
        Title = titulo;
        BackgroundColor = Ui.Fondo;
    }

    /// <summary>Construye el contenido consultando la API.</summary>
    protected abstract Task<View> Construir();

    protected override async void OnAppearing()
    {
        base.OnAppearing();
        if (Content is null) await Recargar();
    }

    protected async Task Recargar()
    {
        Content = new ActivityIndicator { IsRunning = true, Color = Ui.Verde, VerticalOptions = LayoutOptions.Center };
        try
        {
            var vista = await Construir();
            Content = new ScrollView { Content = vista };
        }
        catch (ApiException e)
        {
            if (Expiro(e)) return;
            var reintentar = Ui.Boton("Reintentar");
            reintentar.Clicked += async (_, _) => await Recargar();
            Content = new VerticalStackLayout
            {
                Padding = 24, Spacing = 16, VerticalOptions = LayoutOptions.Center,
                Children = { Ui.Aviso(e.Message, error: true), reintentar }
            };
        }
    }

    /// <summary>true si la sesión expiró (y ya se volvió al login).</summary>
    protected static bool Expiro(ApiException e)
    {
        if (!e.SesionExpirada) return false;
        App.IrAlLogin();
        return true;
    }

    protected static VerticalStackLayout Pila(params View[] vistas)
    {
        var pila = new VerticalStackLayout { Padding = 16, Spacing = 12 };
        foreach (var v in vistas) pila.Children.Add(v);
        return pila;
    }
}

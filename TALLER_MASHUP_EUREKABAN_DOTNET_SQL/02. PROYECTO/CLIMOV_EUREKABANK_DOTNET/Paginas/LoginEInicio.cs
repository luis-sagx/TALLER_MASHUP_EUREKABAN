using ClimovEurekaBank.Api;
using Microsoft.Maui.Controls.Shapes;

namespace ClimovEurekaBank.Paginas;

public sealed class LoginPage : ContentPage
{
    private readonly Entry _usuario = new() { Placeholder = "Usuario", Keyboard = Keyboard.Plain, ReturnType = ReturnType.Next };
    private readonly Entry _clave = new() { Placeholder = "Contraseña", IsPassword = true, ReturnType = ReturnType.Done };
    private readonly VerticalStackLayout _error = new();
    private readonly Button _ingresar = Ui.Boton("Ingresar");

    public LoginPage()
    {
        NavigationPage.SetHasNavigationBar(this, false);
        BackgroundColor = Ui.Fondo;
        _ingresar.Clicked += async (_, _) => await Ingresar();
        _clave.Completed += async (_, _) => await Ingresar();
        _usuario.Completed += (_, _) => _clave.Focus();

        var marca = new Label
        {
            FontSize = 30, FontAttributes = FontAttributes.Bold,
            FormattedText = new FormattedString { Spans = { new Span { Text = "Eureka", TextColor = Ui.Tinta }, new Span { Text = "Bank", TextColor = Ui.Verde } } }
        };
        Content = new ScrollView
        {
            Content = new Border
            {
                Margin = new Thickness(20, 60), Padding = 26, BackgroundColor = Colors.White, Stroke = Ui.Linea,
                StrokeShape = new RoundRectangle { CornerRadius = 22 }, VerticalOptions = LayoutOptions.Center,
                Content = new VerticalStackLayout
                {
                    Spacing = 14,
                    Children =
                    {
                        marca,
                        Ui.Seccion("Banca móvil · .NET + SQL Server"),
                        Ui.Texto("Ingresa a tu cuenta", 24, true),
                        Ui.Texto("Consulta tus cuentas, paga con QR y encuentra la agencia más cercana.", 14, color: Ui.Gris),
                        Ui.Campo(_usuario), Ui.Campo(_clave), _error, _ingresar,
                        Ui.Texto("Servidor: " + EurekaApi.UrlBase, 12, color: Ui.Gris)
                    }
                }
            }
        };
    }

    private async Task Ingresar()
    {
        _error.Children.Clear();
        if (string.IsNullOrWhiteSpace(_usuario.Text) || string.IsNullOrEmpty(_clave.Text))
        {
            _error.Children.Add(Ui.Aviso("Ingresa tu usuario y contraseña.", true));
            return;
        }
        _ingresar.IsEnabled = false; _ingresar.Text = "Ingresando…";
        try
        {
            await EurekaApi.Login(_usuario.Text.Trim(), _clave.Text);
            Application.Current!.Windows[0].Page = Ui.Navegacion(new InicioPage());
        }
        catch (ApiException e) { _error.Children.Add(Ui.Aviso(e.Message, true)); }
        finally { _ingresar.IsEnabled = true; _ingresar.Text = "Ingresar"; }
    }
}

public sealed class InicioPage : ContentPage
{
    private readonly VerticalStackLayout _codigosQr = new() { Spacing = 10 };

    /// <summary>Igual que el panel web del administrador: los QR que el cliente escanea para pagar al comercio.</summary>
    private async Task CargarCodigosQr()
    {
        _codigosQr.Children.Add(Ui.Seccion("Códigos QR de los comercios"));
        _codigosQr.Children.Add(Ui.Texto("El cliente escanea estos códigos desde Pagar con QR para pagar al comercio.", 13, color: Ui.Gris));
        var cargando = new ActivityIndicator { IsRunning = true, Color = Ui.Verde };
        _codigosQr.Children.Add(cargando);
        try
        {
            var codigos = await EurekaApi.CodigosQr();
            if (codigos.Count == 0) _codigosQr.Children.Add(Ui.Aviso("No hay códigos QR activos."));
            foreach (var c in codigos)
            {
                var bytes = Convert.FromBase64String(c.Imagen);
                var imagen = new Image
                {
                    Source = ImageSource.FromStream(() => new MemoryStream(bytes)), WidthRequest = 240, HeightRequest = 240,
                    BackgroundColor = Colors.White, HorizontalOptions = LayoutOptions.Center, Aspect = Aspect.AspectFit
                };
                _codigosQr.Children.Add(Ui.Tarjeta(imagen, Ui.Texto(c.Establecimiento.Nombre, 16, true),
                    Ui.Texto("RUC " + c.Establecimiento.Ruc, 13, color: Ui.Gris),
                    new Label { Text = c.Token, FontSize = 12, FontFamily = "monospace", TextColor = Ui.Tinta }));
            }
        }
        catch (ApiException e)
        {
            if (e.SesionExpirada) { App.IrAlLogin(); return; }
            _codigosQr.Children.Add(Ui.Aviso(e.Message, true));
        }
        catch (FormatException) { _codigosQr.Children.Add(Ui.Aviso("No se pudo leer la imagen del código QR.", true)); }
        finally { _codigosQr.Children.Remove(cargando); }
    }

    public InicioPage()
    {
        Title = "EurekaBank";
        BackgroundColor = Ui.Fondo;
        var usuario = EurekaApi.Usuario;
        var admin = usuario?.EsAdmin == true;
        ToolbarItems.Add(new ToolbarItem("Salir", null, async () => { await EurekaApi.Logout(); App.IrAlLogin(); }));

        (string Titulo, string Detalle, string Icono, Func<Page> Destino)[] opciones =
        [
            ("Cuentas", "Saldos, depósitos y retiros", "$", () => new CuentasPage()),
            ("Movimientos", "Historial de transacciones", "≡", () => new MovimientosPage()),
            ("Conversión", "Saldo en otras monedas", "€", () => new ConversionPage()),
            ("Pagar con QR", "Escanea el código del comercio", "▣", () => new PagarQrPage()),
            (admin ? "Pagos recibidos" : "Mis pagos QR", "Comprobantes de pagos", "✓", () => new HistorialPage()),
            ("Agencias", "Mapa y mejor ruta", "⌖", () => new AgenciasPage()),
        ];

        if (admin) _ = CargarCodigosQr();
        var grilla = new Grid { ColumnDefinitions = { new(GridLength.Star), new(GridLength.Star) }, ColumnSpacing = 12, RowSpacing = 12 };
        for (var i = 0; i < opciones.Length; i++)
        {
            var o = opciones[i];
            var icono = new Border
            {
                WidthRequest = 42, HeightRequest = 42, BackgroundColor = Ui.Menta, StrokeThickness = 0, HorizontalOptions = LayoutOptions.Start,
                StrokeShape = new RoundRectangle { CornerRadius = 12 },
                Content = new Label { Text = o.Icono, FontSize = 20, FontAttributes = FontAttributes.Bold, TextColor = Ui.Verde,
                    HorizontalOptions = LayoutOptions.Center, VerticalOptions = LayoutOptions.Center }
            };
            var tarjeta = Ui.Tarjeta(icono, Ui.Texto(o.Titulo, 16, true), Ui.Texto(o.Detalle, 12, color: Ui.Gris));
            tarjeta.GestureRecognizers.Add(new TapGestureRecognizer { Command = new Command(async () => await Navigation.PushAsync(o.Destino())) });
            if (i / 2 >= grilla.RowDefinitions.Count) grilla.RowDefinitions.Add(new RowDefinition(GridLength.Auto));
            grilla.Add(tarjeta, i % 2, i / 2);
        }

        Content = new ScrollView
        {
            Content = new VerticalStackLayout
            {
                Padding = 16, Spacing = 14,
                Children =
                {
                    Ui.Texto("Hola, " + (usuario?.Nombre ?? ""), 24, true),
                    Ui.Texto((admin ? "Administrador · " : "Cliente · ") + usuario?.Username, 14, color: Ui.Gris),
                    _codigosQr,
                    grilla
                }
            }
        };
    }
}

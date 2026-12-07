using System.Globalization;
using ClimovEurekaBank.Api;

namespace ClimovEurekaBank.Paginas;

/// <summary>Pago con QR: escanear (cámara) o escribir el token, validar en el servidor y confirmar el pago.</summary>
public sealed class PagarQrPage : ContentPage
{
    // Cada pantalla crea sus propios controles: en Android una vista no puede estar en dos
    // layouts a la vez ("The specified child already has a parent").
    private Entry _token = NuevoCampoToken();
    private VerticalStackLayout _mensajes = new() { Spacing = 8 };
    private QrValidado? _qr;
    private List<Cuenta> _cuentas = [];
    private bool _trabajando;

    public PagarQrPage()
    {
        Title = "Pagar con QR";
        BackgroundColor = Ui.Fondo;
        MostrarEscaneo();
    }

    private static Entry NuevoCampoToken() => new() { Placeholder = "Token del QR (3f1c9a2e-5b7d-…)", Keyboard = Keyboard.Plain };

    private void MostrarEscaneo()
    {
        _qr = null;
        var mensajesPrevios = _mensajes.Children.ToList();
        _token = new Entry { Placeholder = _token.Placeholder, Keyboard = Keyboard.Plain, Text = _token.Text };
        _mensajes = new VerticalStackLayout { Spacing = 8 };
        foreach (var m in mensajesPrevios.OfType<Border>()) if (m.Content is Label l) _mensajes.Children.Add(Ui.Aviso(l.Text, l.TextColor == Ui.Rojo));
        var escanear = Ui.Boton("Escanear con la cámara");
        escanear.Clicked += async (_, _) => await Escanear(galeria: false);
        var galeria = Ui.Boton("Elegir imagen del QR", primario: false);
        galeria.Clicked += async (_, _) => await Escanear(galeria: true);
        var continuar = Ui.Boton("Continuar", primario: false);
        continuar.Clicked += async (_, _) => await Validar(_token.Text);
        Content = new ScrollView
        {
            Content = new VerticalStackLayout
            {
                Padding = 16, Spacing = 12,
                Children =
                {
                    Ui.Texto("Toma una foto al código QR del comercio (que salga completo y enfocado), elige una imagen o escribe su token.", 14, color: Ui.Gris),
                    escanear, galeria, Ui.Seccion("O ingresa el código manualmente"), Ui.Campo(_token), continuar, _mensajes
                }
            }
        };
    }

    /// <summary>
    /// Toma una foto con la app de cámara del teléfono (o elige una imagen) y lee el QR con ZXing.Net.
    /// No se usa un visor de cámara dentro de la app: CameraX se cerraba en Android recientes.
    /// </summary>
    private async Task Escanear(bool galeria)
    {
        if (_trabajando) return;
        _mensajes.Children.Clear();
        try
        {
            FileResult? foto;
            if (galeria)
            {
                var fotos = await MediaPicker.Default.PickPhotosAsync(new MediaPickerOptions { Title = "Imagen del código QR", SelectionLimit = 1 });
                foto = fotos?.FirstOrDefault();
            }
            else
            {
                if (!MediaPicker.Default.IsCaptureSupported) { Mensaje("Este teléfono no tiene cámara. Elige una imagen o escribe el token.", true); return; }
                if (await Permissions.RequestAsync<Permissions.Camera>() != PermissionStatus.Granted)
                {
                    Mensaje("Se necesita permiso de cámara para escanear. También puedes elegir una imagen o escribir el token.", true);
                    return;
                }
                foto = await MediaPicker.Default.CapturePhotoAsync(new MediaPickerOptions { Title = "Código QR del comercio" });
            }
            if (foto is null) return;   // el usuario canceló

            _trabajando = true;
            Mensaje("Leyendo el código QR…", false);
            byte[] bytes;
            await using (var flujo = await foto.OpenReadAsync())
            using (var memoria = new MemoryStream())
            {
                await flujo.CopyToAsync(memoria);
                bytes = memoria.ToArray();
            }
            var texto = await Task.Run(() => LectorQr.Leer(bytes));
            _trabajando = false;
            _mensajes.Children.Clear();
            if (texto is null)
            {
                Mensaje("No se encontró un código QR en la imagen. Acércate, que el código salga completo, enfocado y sin reflejos.", true);
                return;
            }
            _token.Text = texto;
            await Validar(texto);
        }
        catch (Exception e) when (e is FeatureNotSupportedException or PermissionException or FeatureNotEnabledException)
        {
            _trabajando = false;
            _mensajes.Children.Clear();
            Mensaje("No se pudo abrir la cámara. Elige una imagen o escribe el token del QR.", true);
        }
    }

    private async Task Validar(string? contenido)
    {
        if (_trabajando) return;
        _mensajes.Children.Clear();
        if (string.IsNullOrWhiteSpace(contenido)) { Mensaje("Escanea un código o escribe el token del QR.", true); return; }
        _trabajando = true;
        try
        {
            var qr = await EurekaApi.ValidarQr(contenido);
            _cuentas = (await EurekaApi.Cuentas()).Where(c => c.Activa && c.Moneda == "USD").ToList();
            _qr = qr;
            MostrarConfirmacion(qr);
        }
        catch (ApiException e) { if (!PaginaBaseExpiro(e)) Mensaje(e.Message, true); }
        finally { _trabajando = false; }
    }

    private void MostrarConfirmacion(QrValidado qr)
    {
        _mensajes = new VerticalStackLayout { Spacing = 8 };
        var cuenta = Ui.Selector("Cuenta de origen");
        foreach (var c in _cuentas) cuenta.Items.Add($"{c.Tipo} {c.NumeroCuenta} · {Ui.Dinero(c.Saldo, c.Moneda)}");
        if (_cuentas.Count > 0) cuenta.SelectedIndex = 0;
        var importe = new Entry { Placeholder = "Importe (USD)", Keyboard = Keyboard.Numeric };
        var confirmar = Ui.Boton("Confirmar pago");
        var cancelar = Ui.Boton("Cancelar", primario: false);
        cancelar.Clicked += (_, _) => { _mensajes.Children.Clear(); MostrarEscaneo(); };
        confirmar.Clicked += async (_, _) =>
        {
            _mensajes.Children.Clear();
            if (cuenta.SelectedIndex < 0) { Mensaje("Selecciona la cuenta de origen.", true); return; }
            if (!Ui.LeerImporte(importe.Text, out var valor)) { Mensaje("Ingresa un importe mayor que cero con hasta dos decimales.", true); return; }
            var origen = _cuentas[cuenta.SelectedIndex];
            if (valor > origen.Saldo) { Mensaje("Saldo insuficiente en la cuenta seleccionada.", true); return; }
            confirmar.IsEnabled = false; confirmar.Text = "Procesando pago…";
            try
            {
                await EurekaApi.Pagar(qr, origen.Id, valor);
                Navigation.InsertPageBefore(new ComprobantePage(), this);
                await Navigation.PopAsync();
            }
            catch (ApiException e)
            {
                if (PaginaBaseExpiro(e)) return;
                if (e.Codigo == 409) { MostrarEscaneo(); }   // clave usada: hay que escanear de nuevo
                Mensaje(e.Message, true);
            }
            finally { confirmar.IsEnabled = true; confirmar.Text = "Confirmar pago"; }
        };

        var e = qr.Establecimiento;
        var datos = new List<View> { Ui.Seccion("Pago a"), Ui.Texto(e.Nombre, 22, true), Ui.Fila("RUC", e.Ruc) };
        if (e.Direccion is not null) datos.Add(Ui.Fila("Dirección", e.Direccion));
        var pila = new VerticalStackLayout { Padding = 16, Spacing = 12, Children = { Ui.Tarjeta([.. datos]), Ui.Seccion("Cuenta de origen") } };
        if (_cuentas.Count == 0) pila.Children.Add(Ui.Aviso("No tienes cuentas activas en USD para pagar.", true));
        else pila.Children.Add(cuenta);
        pila.Children.Add(Ui.Campo(importe));
        pila.Children.Add(confirmar);
        pila.Children.Add(cancelar);
        pila.Children.Add(_mensajes);
        Content = new ScrollView { Content = pila };
    }

    private void Mensaje(string texto, bool error) => _mensajes.Children.Add(Ui.Aviso(texto, error));

    private static bool PaginaBaseExpiro(ApiException e)
    {
        if (!e.SesionExpirada) return false;
        App.IrAlLogin();
        return true;
    }
}

public sealed class ComprobantePage : ContentPage
{
    public ComprobantePage()
    {
        Title = "Comprobante";
        BackgroundColor = Ui.Fondo;
        var volver = Ui.Boton("Volver al inicio");
        volver.Clicked += async (_, _) => await Navigation.PopToRootAsync();
        var pago = EurekaApi.UltimoPago;
        Content = new ScrollView
        {
            Content = pago is null
                ? Ui.Aviso("No hay un pago para mostrar.")
                : new VerticalStackLayout { Padding = 16, Spacing = 12, Children = { Ui.Aviso("Pago realizado correctamente."), Ui.DetallePago(pago), volver } }
        };
    }
}

public sealed class HistorialPage() : PaginaBase(EurekaApi.Usuario?.EsAdmin == true ? "Pagos recibidos" : "Mis pagos QR")
{
    protected override async Task<View> Construir()
    {
        var admin = EurekaApi.Usuario?.EsAdmin == true;
        var pagos = await EurekaApi.Pagos();
        var pila = Pila();
        if (admin && pagos.Count > 0)
        {
            pila.Children.Add(Ui.Tarjeta(
                Ui.Fila("Total recibido", Ui.Dinero(pagos.Where(p => p.Estado == "CONFIRMADO").Sum(p => p.Importe), "USD"), destacado: true),
                Ui.Fila("Pagos", pagos.Count.ToString(CultureInfo.InvariantCulture)),
                Ui.Fila("Clientes distintos", pagos.Select(p => p.Cliente).Where(c => c is not null).Distinct().Count().ToString(CultureInfo.InvariantCulture))));
        }
        if (pagos.Count == 0) pila.Children.Add(Ui.Aviso(admin ? "Aún no se han recibido pagos." : "Aún no has realizado pagos con QR."));
        foreach (var p in pagos) pila.Children.Add(Ui.DetallePago(p));
        return pila;
    }
}

/// <summary>
/// Mashup de agencias: mapa_agencias.html (Leaflet + OpenStreetMap + OSRM) en un WebView.
/// La página se carga con la URL del servidor como base, así consulta /api/agencias en el mismo origen;
/// la app le pasa la ubicación del teléfono.
/// </summary>
public sealed class AgenciasPage : ContentPage
{
    private readonly WebView _web = new();
    private string _llamada = "";

    public AgenciasPage()
    {
        Title = "Agencias cercanas";
        BackgroundColor = Ui.Fondo;
        Content = new ActivityIndicator { IsRunning = true, Color = Ui.Verde, VerticalOptions = LayoutOptions.Center };
        _web.Navigated += async (_, e) =>
        {
            if (e.Result == WebNavigationResult.Success && _llamada.Length > 0)
            {
                var js = _llamada; _llamada = "";   // solo una vez
                await _web.EvaluateJavaScriptAsync(js);
            }
        };
    }

    protected override async void OnAppearing()
    {
        base.OnAppearing();
        if (Content == _web) return;
        var ubicacion = await ObtenerUbicacion();
        await using var archivo = await FileSystem.OpenAppPackageFileAsync("mapa_agencias.html");
        using var lector = new StreamReader(archivo);
        var html = await lector.ReadToEndAsync();
        var lat = ubicacion?.Latitude.ToString(CultureInfo.InvariantCulture) ?? "null";
        var lon = ubicacion?.Longitude.ToString(CultureInfo.InvariantCulture) ?? "null";
        _llamada = $"iniciar('{EurekaApi.UrlAgencias}', {lat}, {lon});";
        _web.Source = new HtmlWebViewSource { Html = html, BaseUrl = EurekaApi.UrlBase };
        Content = _web;
    }

    private static async Task<Location?> ObtenerUbicacion()
    {
        try
        {
            if (await Permissions.RequestAsync<Permissions.LocationWhenInUse>() != PermissionStatus.Granted) return null;
            return await Geolocation.GetLocationAsync(new GeolocationRequest(GeolocationAccuracy.Medium, TimeSpan.FromSeconds(8)))
                ?? await Geolocation.GetLastKnownLocationAsync();
        }
        catch (Exception e) when (e is FeatureNotEnabledException or FeatureNotSupportedException or PermissionException)
        {
            return null;
        }
    }
}

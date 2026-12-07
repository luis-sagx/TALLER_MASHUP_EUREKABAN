using ClimovEurekaBank.Api;

namespace ClimovEurekaBank.Paginas;

public sealed class CuentasPage() : PaginaBase("Mis cuentas")
{
    private string? _mensaje;
    private bool _mensajeError;

    protected override async Task<View> Construir()
    {
        var cuentas = await EurekaApi.Cuentas();
        var pila = Pila();
        if (_mensaje is not null) pila.Children.Add(Ui.Aviso(_mensaje, _mensajeError));
        if (cuentas.Count == 0) pila.Children.Add(Ui.Aviso("No tienes cuentas registradas."));
        foreach (var c in cuentas)
        {
            var vistas = new List<View>
            {
                Ui.Texto($"{c.Tipo} · {c.NumeroCuenta}", 14, color: Ui.Gris),
                Ui.Texto(Ui.Dinero(c.Saldo, c.Moneda), 26, true),
                Ui.Texto(c.Activa ? "Cuenta activa" : "Cuenta " + c.Estado.ToLowerInvariant(), 12, color: c.Activa ? Ui.Verde : Ui.Rojo)
            };
            if (c.Activa)
            {
                var depositar = Ui.Boton("Depositar");
                var retirar = Ui.Boton("Retirar", primario: false);
                depositar.Clicked += async (_, _) => await Operar(c, true);
                retirar.Clicked += async (_, _) => await Operar(c, false);
                var botones = new Grid { ColumnDefinitions = { new(GridLength.Star), new(GridLength.Star) }, ColumnSpacing = 10, Margin = new Thickness(0, 6, 0, 0) };
                botones.Add(depositar, 0); botones.Add(retirar, 1);
                vistas.Add(botones);
            }
            pila.Children.Add(Ui.Tarjeta([.. vistas]));
        }
        return pila;
    }

    private async Task Operar(Cuenta cuenta, bool deposito)
    {
        var texto = await DisplayPromptAsync(deposito ? "Depósito simulado" : "Retiro simulado",
            $"Cuenta {cuenta.NumeroCuenta} · saldo {Ui.Dinero(cuenta.Saldo, cuenta.Moneda)}\nMonto ({cuenta.Moneda}):",
            "Confirmar", "Cancelar", "0.00", maxLength: 16, keyboard: Keyboard.Numeric);
        if (texto is null) return;
        if (!Ui.LeerImporte(texto, out var monto))
        {
            (_mensaje, _mensajeError) = ("Ingresa un monto mayor que cero con hasta dos decimales.", true);
        }
        else
        {
            try { (_mensaje, _mensajeError) = (await EurekaApi.Operar(cuenta.Id, deposito, monto), false); }
            catch (ApiException e)
            {
                if (Expiro(e)) return;
                (_mensaje, _mensajeError) = (e.Message, true);
            }
        }
        await Recargar();
    }
}

public sealed class MovimientosPage() : PaginaBase("Movimientos")
{
    protected override async Task<View> Construir()
    {
        var movimientos = await EurekaApi.Movimientos();
        var pila = Pila();
        if (movimientos.Count == 0) pila.Children.Add(Ui.Aviso("Todavía no hay movimientos."));
        foreach (var m in movimientos)
        {
            var entrada = m.Tipo == "DEPOSITO" || m.Tipo.EndsWith("ENTRADA", StringComparison.Ordinal);
            var cabecera = new Grid { ColumnDefinitions = { new(GridLength.Star), new(GridLength.Auto) } };
            cabecera.Add(Ui.Texto(m.Tipo.Replace('_', ' '), 15, true), 0);
            cabecera.Add(Ui.Texto((entrada ? "+ " : "- ") + Ui.Dinero(m.Valor, "USD"), 15, true, entrada ? Ui.Verde : Ui.Rojo), 1);
            var vistas = new List<View> { cabecera };
            if (m.Descripcion is not null) vistas.Add(Ui.Texto(m.Descripcion, 14));
            vistas.Add(Ui.Fila("Cuenta " + m.NumeroCuenta, m.Fecha ?? ""));
            vistas.Add(Ui.Fila("Saldo resultante", Ui.Dinero(m.SaldoResultante, "USD")));
            pila.Children.Add(Ui.Tarjeta([.. vistas]));
        }
        return pila;
    }
}

/// <summary>Mashup con la API pública Frankfurter (vía el servidor): saldo de una cuenta en otra moneda.</summary>
public sealed class ConversionPage() : PaginaBase("Conversión de saldo")
{
    protected override async Task<View> Construir()
    {
        var cuentas = await EurekaApi.Cuentas();
        var monedas = await EurekaApi.Monedas();

        var cuenta = Ui.Selector("Cuenta");
        foreach (var c in cuentas) cuenta.Items.Add($"{c.NumeroCuenta} · {Ui.Dinero(c.Saldo, c.Moneda)}");
        if (cuentas.Count > 0) cuenta.SelectedIndex = 0;
        var moneda = Ui.Selector("Moneda destino");
        foreach (var m in monedas) moneda.Items.Add(m);
        moneda.SelectedIndex = Math.Max(0, monedas.IndexOf("EUR"));

        var resultado = new VerticalStackLayout();
        var convertir = Ui.Boton("Convertir");
        convertir.Clicked += async (_, _) =>
        {
            if (cuenta.SelectedIndex < 0 || moneda.SelectedIndex < 0) return;
            convertir.IsEnabled = false; convertir.Text = "Consultando Frankfurter…";
            resultado.Children.Clear();
            try
            {
                var r = await EurekaApi.Convertir(cuentas[cuenta.SelectedIndex].Id, monedas[moneda.SelectedIndex]);
                resultado.Children.Add(Ui.Tarjeta(
                    Ui.Texto(Ui.Dinero(r.ImporteOriginal, r.MonedaOrigen), 15, color: Ui.Gris),
                    Ui.Texto("= " + Ui.Dinero(r.ImporteConvertido, r.MonedaDestino), 28, true, Ui.Verde),
                    Ui.Fila("Tasa", $"1 {r.MonedaOrigen} = {r.Tasa.ToString("0.#####", System.Globalization.CultureInfo.InvariantCulture)} {r.MonedaDestino}"),
                    Ui.Fila("Fecha de la tasa", r.FechaTasa),
                    Ui.Texto("Valor informativo: no modifica el saldo de la cuenta.", 12, color: Ui.Gris)));
            }
            catch (ApiException e) { if (!Expiro(e)) resultado.Children.Add(Ui.Aviso(e.Message, true)); }
            finally { convertir.IsEnabled = true; convertir.Text = "Convertir"; }
        };

        return Pila(
            Ui.Texto("Consulta cuánto vale el saldo de tu cuenta en otra moneda. Las tasas vienen de la API pública Frankfurter (Banco Central Europeo).", 14, color: Ui.Gris),
            Ui.Seccion("Cuenta"), cuenta, Ui.Seccion("Moneda destino"), moneda, convertir, resultado);
    }
}

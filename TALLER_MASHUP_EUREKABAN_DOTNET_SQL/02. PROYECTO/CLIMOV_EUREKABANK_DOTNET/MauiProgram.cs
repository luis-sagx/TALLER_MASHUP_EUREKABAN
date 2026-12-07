using ZXing.Net.Maui.Controls;

namespace ClimovEurekaBank;

public static class MauiProgram
{
    public static MauiApp CreateMauiApp()
    {
        var builder = MauiApp.CreateBuilder();
        builder.UseMauiApp<App>()
               .UseBarcodeReader();   // ZXing.Net.Maui: lector de códigos QR con la cámara
        return builder.Build();
    }
}

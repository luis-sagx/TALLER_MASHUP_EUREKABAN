using Android.Graphics;
using ZXing;
using ZXing.Common;

namespace ClimovEurekaBank.Paginas;

/// <summary>Lee el texto de un código QR desde una foto (cámara del teléfono o galería) con ZXing.Net.</summary>
public static class LectorQr
{
    /// <summary>Texto del QR, o null si no se encontró ninguno en la imagen.</summary>
    public static string? Leer(byte[] imagen)
    {
        // Se prueba a dos resoluciones: una foto de 12 MP es lenta de analizar completa y a veces
        // un QR pequeño en la foto solo se distingue con más resolución.
        foreach (var ladoMaximo in new[] { 1200, 2400 })
        {
            var texto = LeerA(imagen, ladoMaximo);
            if (texto is not null) return texto;
        }
        return null;
    }

    private static string? LeerA(byte[] imagen, int ladoMaximo)
    {
        var limites = new BitmapFactory.Options { InJustDecodeBounds = true };
        BitmapFactory.DecodeByteArray(imagen, 0, imagen.Length, limites);
        if (limites.OutWidth <= 0 || limites.OutHeight <= 0) return null;
        var muestreo = 1;
        while (Math.Max(limites.OutWidth, limites.OutHeight) / (muestreo * 2) >= ladoMaximo) muestreo *= 2;

        using var bitmap = BitmapFactory.DecodeByteArray(imagen, 0, imagen.Length,
            new BitmapFactory.Options { InSampleSize = muestreo, InPreferredConfig = Bitmap.Config.Argb8888 });
        if (bitmap is null) return null;
        int ancho = bitmap.Width, alto = bitmap.Height;
        var pixeles = new int[ancho * alto];
        bitmap.GetPixels(pixeles, 0, ancho, 0, 0, ancho, alto);
        // Cada int es ARGB; en memoria (little-endian) queda B, G, R, A.
        var bytes = new byte[pixeles.Length * 4];
        Buffer.BlockCopy(pixeles, 0, bytes, 0, bytes.Length);

        var lector = new BarcodeReaderGeneric
        {
            AutoRotate = true,
            Options = new DecodingOptions { PossibleFormats = [BarcodeFormat.QR_CODE], TryHarder = true, TryInverted = true }
        };
        return lector.Decode(new RGBLuminanceSource(bytes, ancho, alto, RGBLuminanceSource.BitmapFormat.BGRA32))?.Text;
    }
}

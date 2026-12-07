package ec.edu.monster.integration;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Construye el enlace público de pago que codifica la imagen QR. */
public final class URLPagoQR {

    private URLPagoQR() {
    }

    public static String generar(String urlBase, String contexto, String token) {
        if (urlBase == null || urlBase.isBlank()) {
            throw new IllegalArgumentException("Configure EUREKA_PUBLIC_BASE_URL en el archivo .env.");
        }
        URI base;
        try {
            base = URI.create(urlBase.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("EUREKA_PUBLIC_BASE_URL no es una URL válida.", e);
        }
        String esquema = base.getScheme();
        if (!base.isAbsolute() || base.getHost() == null || base.getRawUserInfo() != null
                || (base.getRawQuery() != null && !base.getRawQuery().isEmpty())
                || (base.getRawFragment() != null && !base.getRawFragment().isEmpty())
                || !("http".equalsIgnoreCase(esquema) || "https".equalsIgnoreCase(esquema))) {
            throw new IllegalArgumentException(
                "EUREKA_PUBLIC_BASE_URL debe ser una URL base http o https sin ruta, consulta ni fragmento.");
        }
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("El token del código QR es obligatorio.");
        }

        String path = contexto == null ? "" : contexto.trim();
        if (path.startsWith("/")) path = path.substring(1);
        while (path.endsWith("/")) path = path.substring(0, path.length() - 1);
        String destino = (path.isEmpty() ? "" : path + "/")
            + "pago/qr?token=" + URLEncoder.encode(token, StandardCharsets.UTF_8);
        String raiz = urlBase.trim().replaceAll("/+$", "") + "/";
        return URI.create(raiz).resolve(destino).toASCIIString();
    }
}

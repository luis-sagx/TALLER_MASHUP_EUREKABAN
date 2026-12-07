package ec.edu.monster.controller;

import ec.edu.monster.service.QRService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;

/**
 * Devuelve la imagen PNG de un código QR (solo ADMIN).
 * Ej.: /qr/imagen?id=1
 */
@WebServlet("/qr/imagen")
public class QRServlet extends ServletBase {

    private final transient QRService qrService = new QRService();

    @Override
    protected void procesarGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        if (!SesionUtil.esAdmin(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        Long idQR;
        try {
            idQR = Long.valueOf(request.getParameter("id"));
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        Optional<byte[]> imagen;
        try {
            imagen = qrService.generarImagen(idQR, request.getContextPath());
        } catch (IllegalArgumentException | IllegalStateException e) {
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, e.getMessage());
            return;
        }
        if (imagen.isEmpty()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        response.setContentType("image/png");
        response.setHeader("Cache-Control", "no-store");
        response.setContentLength(imagen.get().length);
        response.getOutputStream().write(imagen.get());
    }
}

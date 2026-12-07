package ec.edu.monster.controller;

import ec.edu.monster.model.CodigoQR;
import ec.edu.monster.model.Cuenta;
import ec.edu.monster.service.PagoService;
import ec.edu.monster.service.QRService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Recibe el token leído del QR, identifica al establecimiento y muestra la
 * pantalla de confirmación. Identificar al comercio NO autoriza el pago.
 */
@WebServlet("/pago/qr")
public class PagoQRServlet extends ServletBase {

    private final transient QRService qrService = new QRService();
    private final transient PagoService pagoService = new PagoService();

    @Override
    protected void procesarGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {

        Long clienteId = SesionUtil.clienteAutenticado(request);
        if (clienteId == null) {
            String destino = request.getRequestURI().substring(request.getContextPath().length());
            if (request.getQueryString() != null && !request.getQueryString().isBlank()) {
                destino += "?" + request.getQueryString();
            }
            response.sendRedirect(request.getContextPath() + "/login?returnUrl="
                + URLEncoder.encode(destino, StandardCharsets.UTF_8));
            return;
        }

        String token = request.getParameter("token");
        if (!QRService.esTokenValido(token)) {
            request.setAttribute("mensaje", "El código QR no tiene un formato válido.");
            request.getRequestDispatcher("/WEB-INF/views/pago-error.jsp").forward(request, response);
            return;
        }

        Optional<CodigoQR> qr = qrService.buscarVigente(token);
        if (qr.isEmpty()) {
            request.setAttribute("mensaje",
                "El código QR no existe, está inactivo o ha expirado.");
            request.getRequestDispatcher("/WEB-INF/views/pago-error.jsp").forward(request, response);
            return;
        }

        List<Cuenta> cuentas = pagoService.cuentasDisponibles(clienteId);

        // Clave de idempotencia generada en el servidor y guardada en la sesión,
        // vinculada a este QR. ConfirmarPagoServlet solo acepta claves emitidas aquí,
        // así que también funciona como token anti-CSRF del formulario.
        String clave = UUID.randomUUID().toString();
        PagosPendientes.de(request.getSession()).registrar(clave, token);

        request.setAttribute("establecimiento", qr.get().getEstablecimiento());
        request.setAttribute("token", token);
        request.setAttribute("cuentas", cuentas);
        request.setAttribute("claveIdempotencia", clave);
        request.getRequestDispatcher("/WEB-INF/views/confirmar-pago.jsp").forward(request, response);
    }
}

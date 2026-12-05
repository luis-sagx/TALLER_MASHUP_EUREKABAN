package ec.edu.monster.controller;

import ec.edu.monster.service.PagoService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Recibe la autorización del cliente y ejecuta el pago con PagoService. */
@WebServlet("/pago/confirmar")
public class ConfirmarPagoServlet extends ServletBase {

    private static final Logger LOG = Logger.getLogger(ConfirmarPagoServlet.class.getName());

    private final transient PagoService servicio = new PagoService();

    @Override
    protected void procesarPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {

        Long idCliente = SesionUtil.clienteAutenticado(request);
        if (idCliente == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        String token = request.getParameter("token");
        String clave = request.getParameter("claveIdempotencia");

        // La clave debe haber sido emitida por PagoQRServlet en ESTA sesión y
        // para ESTE QR (idempotencia + protección CSRF).
        PagosPendientes pendientes = PagosPendientes.de(request.getSession());
        if (!pendientes.esValida(clave, token)) {
            mostrarError(request, response,
                "La solicitud de pago no es válida o ya fue procesada. Escanee el código QR nuevamente.");
            return;
        }

        Long idCuenta;
        BigDecimal importe;
        try {
            idCuenta = Long.valueOf(request.getParameter("idCuenta"));
            importe = new BigDecimal(request.getParameter("importe"));
        } catch (NumberFormatException | NullPointerException e) {
            mostrarError(request, response, "Revise la cuenta y el importe ingresados.");
            return;
        }

        try {
            String referencia = servicio.procesarPago(idCliente, idCuenta, token, importe, clave);
            pendientes.consumir(clave);

            // Post/Redirect/Get: recargar el comprobante no repite el pago.
            response.sendRedirect(request.getContextPath()
                + "/pago/comprobante?referencia="
                + URLEncoder.encode(referencia, StandardCharsets.UTF_8));

        } catch (IllegalStateException e) {            // RN11: ya procesado
            pendientes.consumir(clave);
            mostrarError(request, response, "Este pago ya fue procesado anteriormente.");
        } catch (IllegalArgumentException e) {         // reglas de negocio
            mostrarError(request, response, e.getMessage());
        } catch (SecurityException e) {                // cuenta ajena
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (RuntimeException e) {                 // error interno: no revelar detalles
            LOG.log(Level.SEVERE, "Error al procesar pago QR", e);
            mostrarError(request, response,
                "No se pudo procesar el pago. No se realizó ningún débito. Intente más tarde.");
        }
    }

    private void mostrarError(HttpServletRequest request, HttpServletResponse response, String mensaje)
            throws ServletException, IOException {
        request.setAttribute("mensaje", mensaje);
        request.getRequestDispatcher("/WEB-INF/views/pago-error.jsp").forward(request, response);
    }
}

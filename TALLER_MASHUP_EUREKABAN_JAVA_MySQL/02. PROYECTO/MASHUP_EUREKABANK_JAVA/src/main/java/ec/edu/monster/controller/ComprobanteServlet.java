package ec.edu.monster.controller;

import ec.edu.monster.model.Pago;
import ec.edu.monster.repository.PagoRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;

/**
 * Comprobante electrónico. Se arma siempre desde el pago guardado en la BD,
 * nunca con datos enviados por el navegador, y solo para su dueño.
 */
@WebServlet("/pago/comprobante")
public class ComprobanteServlet extends ServletBase {

    private final transient PagoRepository repositorio = new PagoRepository();

    @Override
    protected void procesarGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {

        Long clienteId = SesionUtil.clienteAutenticado(request);
        if (clienteId == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        String referencia = request.getParameter("referencia");
        if (referencia == null || referencia.isBlank() || referencia.length() > 50) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        // El admin puede ver el comprobante de cualquier pago; el cliente solo los suyos.
        Optional<Pago> pago = SesionUtil.esAdmin(request)
            ? repositorio.buscarPorReferencia(referencia)
            : repositorio.buscarComprobante(referencia, clienteId);
        if (pago.isEmpty()) {
            // Mismo 404 si no existe o es de otro cliente: no revela si existe.
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        request.setAttribute("pago", pago.get());
        request.getRequestDispatcher("/WEB-INF/views/comprobante.jsp").forward(request, response);
    }
}

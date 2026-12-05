package ec.edu.monster.controller;

import ec.edu.monster.repository.PagoRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Historial de pagos QR del cliente autenticado. */
@WebServlet("/pagos/historial")
public class HistorialPagosServlet extends ServletBase {

    private final transient PagoRepository repositorio = new PagoRepository();

    @Override
    protected void procesarGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {

        Long clienteId = SesionUtil.clienteAutenticado(request);
        if (clienteId == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        // El admin no paga: "Pagos QR" le muestra los pagos recibidos de todos los clientes.
        if (SesionUtil.esAdmin(request)) {
            response.sendRedirect(request.getContextPath() + "/admin/pagos");
            return;
        }

        request.setAttribute("pagos", repositorio.listarPorCliente(clienteId));
        request.getRequestDispatcher("/WEB-INF/views/historial-pagos.jsp").forward(request, response);
    }
}

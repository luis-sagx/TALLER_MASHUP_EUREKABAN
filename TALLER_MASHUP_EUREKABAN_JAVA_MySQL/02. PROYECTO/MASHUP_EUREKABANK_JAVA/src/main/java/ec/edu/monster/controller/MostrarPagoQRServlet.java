package ec.edu.monster.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Muestra la pantalla del escáner QR (enlace "Pagar mediante QR" del dashboard). */
@WebServlet("/pago-qr")
public class MostrarPagoQRServlet extends ServletBase {

    @Override
    protected void procesarGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {

        if (SesionUtil.clienteAutenticado(request) == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        request.getRequestDispatcher("/WEB-INF/views/pago-qr.jsp").forward(request, response);
    }
}

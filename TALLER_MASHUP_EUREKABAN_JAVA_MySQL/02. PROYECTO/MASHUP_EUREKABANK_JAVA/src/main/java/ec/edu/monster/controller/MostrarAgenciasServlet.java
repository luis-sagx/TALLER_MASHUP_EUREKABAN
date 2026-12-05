package ec.edu.monster.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Pantalla del mapa de agencias (enlace "Agencias" del menú). */
@WebServlet("/agencias")
public class MostrarAgenciasServlet extends ServletBase {

    @Override
    protected void procesarGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {

        if (SesionUtil.clienteAutenticado(request) == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        request.getRequestDispatcher("/WEB-INF/views/agencias.jsp").forward(request, response);
    }
}

package ec.edu.monster.controller;

import ec.edu.monster.model.Pago;
import ec.edu.monster.repository.PagoRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

/** Todos los pagos QR recibidos por los comercios: quién pagó, cuánto y cuándo (solo ADMIN). */
@WebServlet("/admin/pagos")
public class PagosRecibidosServlet extends ServletBase {

    private final transient PagoRepository repositorio = new PagoRepository();

    @Override
    protected void procesarGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {

        if (SesionUtil.clienteAutenticado(request) == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        if (!SesionUtil.esAdmin(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        List<Pago> pagos = repositorio.listarTodos();
        BigDecimal total = pagos.stream()
            .filter(p -> "CONFIRMADO".equals(p.getEstado()))
            .map(Pago::getImporte)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        long clientes = pagos.stream().map(p -> p.getCliente().getIdCliente()).distinct().count();

        request.setAttribute("pagos", pagos);
        request.setAttribute("totalRecibido", total);
        request.setAttribute("clientesDistintos", clientes);
        request.getRequestDispatcher("/WEB-INF/views/pagos-recibidos.jsp").forward(request, response);
    }
}

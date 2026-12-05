package ec.edu.monster.controller;
import ec.edu.monster.service.CuentaService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
@WebServlet("/cuentas")
public class CuentaServlet extends ServletBase {
    private final transient CuentaService service =new CuentaService();
    @Override protected void procesarGet(HttpServletRequest req,HttpServletResponse res) throws ServletException,IOException {
        Long clienteId=(Long)req.getSession(false).getAttribute("clienteId");
        try {
            req.setAttribute("cuentas",service.listarPorCliente(clienteId));
            req.setAttribute("resultado",mensaje(req.getParameter("resultado")));
            req.getRequestDispatcher("/WEB-INF/views/cuentas.jsp").forward(req,res);
        } catch(RuntimeException e) {
            getServletContext().log("No se pudieron cargar las cuentas",e);
            res.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE,"No se pudieron cargar las cuentas.");
        }
    }
    private String mensaje(String key) {
        if(key==null) return null;
        return switch(key) {
            case "deposito" -> "Depósito registrado correctamente.";
            case "retiro" -> "Retiro registrado correctamente.";
            case "error" -> "No se pudo completar la operación. Revisa el importe y el saldo.";
            default -> null;
        };
    }
}

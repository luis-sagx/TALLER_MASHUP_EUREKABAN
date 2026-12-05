package ec.edu.monster.controller;
import ec.edu.monster.service.ClienteService;
import ec.edu.monster.service.CuentaService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet("/dashboard")
public class DashboardServlet extends ServletBase {
    private final transient ClienteService clientes =new ClienteService();
    private final transient CuentaService cuentas =new CuentaService();
    private final transient ec.edu.monster.service.QRService qrService =new ec.edu.monster.service.QRService();
    @Override protected void procesarGet(HttpServletRequest req,HttpServletResponse res) throws ServletException,IOException {
        Long clienteId=(Long)req.getSession(false).getAttribute("clienteId");
        try {
            req.setAttribute("cliente",clientes.obtenerPorId(clienteId));
            req.setAttribute("cuentas",cuentas.listarPorCliente(clienteId));
            if(SesionUtil.esAdmin(req)) req.setAttribute("codigosQR",qrService.listarVigentes());
            req.getRequestDispatcher("/WEB-INF/views/dashboard.jsp").forward(req,res);
        } catch(RuntimeException e) {
            getServletContext().log("No se pudo cargar el panel del cliente",e);
            res.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE,"No se pudieron cargar los datos bancarios.");
        }
    }
}

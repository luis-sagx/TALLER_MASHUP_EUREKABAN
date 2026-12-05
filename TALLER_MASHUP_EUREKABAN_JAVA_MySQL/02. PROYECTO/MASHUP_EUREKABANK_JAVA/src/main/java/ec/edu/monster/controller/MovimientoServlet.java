package ec.edu.monster.controller;
import ec.edu.monster.service.CuentaService;
import ec.edu.monster.service.MovimientoService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.math.BigDecimal;
@WebServlet("/movimientos")
public class MovimientoServlet extends ServletBase {
    private final transient MovimientoService movimientos =new MovimientoService();
    private final transient CuentaService cuentas =new CuentaService();
    @Override protected void procesarGet(HttpServletRequest req,HttpServletResponse res) throws ServletException,IOException {
        Long clienteId=(Long)req.getSession(false).getAttribute("clienteId");
        try {
            req.setAttribute("movimientos",movimientos.listarPorCliente(clienteId));
            req.getRequestDispatcher("/WEB-INF/views/movimientos.jsp").forward(req,res);
        } catch(RuntimeException e) {
            getServletContext().log("No se pudieron cargar los movimientos",e);
            res.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE,"No se pudieron cargar los movimientos.");
        }
    }
    @Override protected void procesarPost(HttpServletRequest req,HttpServletResponse res) throws IOException {
        req.setCharacterEncoding("UTF-8");
        Long clienteId=(Long)req.getSession(false).getAttribute("clienteId");
        try {
            Long cuentaId=Long.valueOf(req.getParameter("cuentaId"));
            BigDecimal monto=new BigDecimal(req.getParameter("monto"));
            String tipo=req.getParameter("tipo");
            if("DEPOSITO".equals(tipo)) cuentas.depositar(cuentaId,clienteId,monto);
            else if("RETIRO".equals(tipo)) cuentas.retirar(cuentaId,clienteId,monto);
            else throw new IllegalArgumentException("Tipo de operación inválido.");
            res.sendRedirect(req.getContextPath()+"/cuentas?resultado="+("DEPOSITO".equals(tipo)?"deposito":"retiro"));
        } catch(IllegalArgumentException e) {
            // NumberFormatException extiende IllegalArgumentException; no combinar ambos tipos en un multi-catch.
            res.sendRedirect(req.getContextPath()+"/cuentas?resultado=error");
        } catch(RuntimeException e) {
            getServletContext().log("No se pudo registrar la operación bancaria",e);
            res.sendRedirect(req.getContextPath()+"/cuentas?resultado=error");
        }
    }
}

package ec.edu.monster.controller;
import ec.edu.monster.service.ConversionService;
import ec.edu.monster.service.CuentaService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;
@WebServlet("/conversion")
public class ConversionServlet extends ServletBase {
    private static final List<String> MONEDAS=List.of("USD","EUR","GBP","CAD","JPY","CHF","AUD");
    private final transient CuentaService cuentas =new CuentaService();
    private final transient ConversionService conversion =new ConversionService();
    @Override protected void procesarGet(HttpServletRequest req,HttpServletResponse res) throws ServletException,IOException {
        req.setAttribute("cuentas",cuentas.listarPorCliente(clienteId(req)));
        req.setAttribute("monedas",MONEDAS);
        req.getRequestDispatcher("/WEB-INF/views/conversion.jsp").forward(req,res);
    }
    @Override protected void procesarPost(HttpServletRequest req,HttpServletResponse res) throws ServletException,IOException {
        req.setCharacterEncoding("UTF-8"); req.setAttribute("monedas",MONEDAS);
        try {
            Long id=Long.valueOf(req.getParameter("cuentaId"));
            var cuenta=cuentas.obtenerCuentaCliente(id,clienteId(req));
            req.setAttribute("cuentaSeleccionada",id);
            req.setAttribute("resultado",conversion.convertir(cuenta.getSaldo(),cuenta.getMoneda(),req.getParameter("monedaDestino")));
        } catch(IllegalArgumentException e) { req.setAttribute("error",e.getMessage()); }
        catch(RuntimeException e) {
            getServletContext().log("No se pudo consultar la conversión",e);
            req.setAttribute("error","No se pudo consultar el servicio de tasas. Intenta nuevamente más tarde.");
        }
        req.setAttribute("cuentas",cuentas.listarPorCliente(clienteId(req)));
        req.getRequestDispatcher("/WEB-INF/views/conversion.jsp").forward(req,res);
    }
    private Long clienteId(HttpServletRequest req) { return (Long)req.getSession(false).getAttribute("clienteId"); }
}

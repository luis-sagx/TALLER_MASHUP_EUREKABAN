package ec.edu.monster.controller;
import ec.edu.monster.model.Usuario;
import ec.edu.monster.service.AutenticacionService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet("/login")
public class LoginServlet extends ServletBase {
    private final transient AutenticacionService autenticacion =new AutenticacionService();
    @Override protected void procesarGet(HttpServletRequest req,HttpServletResponse res) throws ServletException,IOException {
        req.setAttribute("returnUrl", destinoLocal(req));
        HttpSession session=req.getSession(false);
        if(session!=null && session.getAttribute("clienteId")!=null) { res.sendRedirect(urlDestino(req)); return; }
        req.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(req,res);
    }
    @Override protected void procesarPost(HttpServletRequest req,HttpServletResponse res) throws ServletException,IOException {
        req.setCharacterEncoding("UTF-8");
        req.setAttribute("returnUrl", destinoLocal(req));
        Usuario usuario=autenticacion.autenticar(req.getParameter("username"),req.getParameter("password")).orElse(null);
        if(usuario==null) {
            req.setAttribute("error","Usuario o contraseña incorrectos.");
            req.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(req,res); return;
        }
        HttpSession previous=req.getSession(false); if(previous!=null) previous.invalidate();
        HttpSession session=req.getSession(true);
        session.setAttribute("clienteId",usuario.getCliente().getIdCliente());
        session.setAttribute("username",usuario.getUsername());
        session.setAttribute("rol",usuario.getRol());
        session.setMaxInactiveInterval(30*60);
        res.sendRedirect(urlDestino(req));
    }

    private static String destinoLocal(HttpServletRequest req) {
        String destino = req.getParameter("returnUrl");
        if (destino == null || !destino.startsWith("/") || destino.startsWith("//")
                || destino.startsWith("/\\") || destino.contains("\\")
                || destino.contains("\r") || destino.contains("\n")) {
            return "/dashboard";
        }
        return destino;
    }

    private static String urlDestino(HttpServletRequest req) {
        return req.getContextPath() + destinoLocal(req);
    }
}

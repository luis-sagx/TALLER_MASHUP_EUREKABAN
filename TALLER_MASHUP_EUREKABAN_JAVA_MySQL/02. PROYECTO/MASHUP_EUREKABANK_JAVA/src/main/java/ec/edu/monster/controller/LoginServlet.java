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
        HttpSession session=req.getSession(false);
        if(session!=null && session.getAttribute("clienteId")!=null) { res.sendRedirect(req.getContextPath()+"/dashboard"); return; }
        req.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(req,res);
    }
    @Override protected void procesarPost(HttpServletRequest req,HttpServletResponse res) throws ServletException,IOException {
        req.setCharacterEncoding("UTF-8");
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
        res.sendRedirect(req.getContextPath()+"/dashboard");
    }
}

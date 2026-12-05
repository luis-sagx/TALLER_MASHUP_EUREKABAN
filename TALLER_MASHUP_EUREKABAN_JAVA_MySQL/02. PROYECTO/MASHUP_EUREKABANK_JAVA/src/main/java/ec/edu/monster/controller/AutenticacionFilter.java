package ec.edu.monster.controller;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebFilter(urlPatterns={"/dashboard","/cuentas","/movimientos","/conversion"})
public class AutenticacionFilter implements Filter {
    @Override public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req=(HttpServletRequest)request;
        HttpServletResponse res=(HttpServletResponse)response;
        HttpSession session=req.getSession(false);
        if(session==null || session.getAttribute("clienteId")==null) {
            res.sendRedirect(req.getContextPath()+"/login"); return;
        }
        chain.doFilter(request,response);
    }
}

package ec.edu.monster.controller;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
@WebServlet("/logout")
public class LogoutServlet extends ServletBase {
    @Override protected void procesarPost(HttpServletRequest req,HttpServletResponse res) throws IOException {
        HttpSession session=req.getSession(false); if(session!=null) session.invalidate();
        res.sendRedirect(req.getContextPath()+"/login");
    }
}

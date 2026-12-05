package ec.edu.monster.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * Lectura de la sesión del usuario autenticado.
 *
 * CONTRATO CON LoginServlet: al iniciar sesión debe guardar
 *   session.setAttribute("clienteId", Long)   // id_cliente del usuario
 *   session.setAttribute("rol", String)       // "CLIENTE" o "ADMIN"
 */
final class SesionUtil {

    static final String CLIENTE_ID = "clienteId";
    static final String ROL = "rol";

    private SesionUtil() {
    }

    /** id del cliente autenticado, o null si no hay sesión. */
    static Long clienteAutenticado(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object id = session.getAttribute(CLIENTE_ID);
        return id instanceof Long clienteId ? clienteId : null;
    }

    static boolean esAdmin(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null && "ADMIN".equals(session.getAttribute(ROL));
    }
}

package ec.edu.monster.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Base de todos los servlets de EurekaBank.
 *
 * doGet y doPost atrapan cualquier excepción que escape de procesarGet/procesarPost:
 * la registran en el log y responden un 500 genérico, sin exponer detalles internos
 * (pila de llamadas, clases, SQL) en la página de error del servidor.
 *
 * Cada servlet implementa procesarGet y/o procesarPost en lugar de doGet/doPost.
 */
public abstract class ServletBase extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(ServletBase.class.getName());

    @FunctionalInterface
    private interface Accion {
        void ejecutar(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException;
    }

    @Override
    protected final void doGet(HttpServletRequest request, HttpServletResponse response) {
        atender(request, response, this::procesarGet);
    }

    @Override
    protected final void doPost(HttpServletRequest request, HttpServletResponse response) {
        atender(request, response, this::procesarPost);
    }

    /** Por defecto responde 405 "método no permitido", igual que HttpServlet. */
    protected void procesarGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        super.doGet(request, response);
    }

    /** Por defecto responde 405 "método no permitido", igual que HttpServlet. */
    protected void procesarPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        super.doPost(request, response);
    }

    private void atender(HttpServletRequest request, HttpServletResponse response, Accion accion) {
        try {
            accion.ejecutar(request, response);
        } catch (ServletException | IOException | RuntimeException e) {
            LOG.log(Level.SEVERE, e, () -> "Error no controlado en " + getClass().getSimpleName());
            responderError(response);
        }
    }

    private static void responderError(HttpServletResponse response) {
        if (response.isCommitted()) {
            return; // ya se envió parte de la respuesta: no se puede cambiar el estado
        }
        try {
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        } catch (IOException e) {
            LOG.log(Level.WARNING, "No se pudo enviar la respuesta de error", e);
        }
    }
}

package ec.edu.monster.controller;

import jakarta.servlet.http.HttpSession;
import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Claves de idempotencia emitidas al cliente en su sesión (clave -> token QR).
 * Una clave solo se puede usar una vez y solo con el QR para el que se emitió.
 */
final class PagosPendientes implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final String ATRIBUTO = "pagosQRPendientes";
    private static final int MAXIMO = 20;

    private final Map<String, String> claves = new LinkedHashMap<>();

    /**
     * Candado propio para crear el objeto una sola vez por sesión. No se sincroniza
     * sobre la HttpSession: el servidor puede entregar objetos distintos que la
     * representan, así que no es un candado confiable.
     */
    private static final Object CANDADO = new Object();

    static PagosPendientes de(HttpSession session) {
        synchronized (CANDADO) {
            PagosPendientes pendientes = (PagosPendientes) session.getAttribute(ATRIBUTO);
            if (pendientes == null) {
                pendientes = new PagosPendientes();
                session.setAttribute(ATRIBUTO, pendientes);
            }
            return pendientes;
        }
    }

    synchronized void registrar(String clave, String token) {
        if (claves.size() >= MAXIMO) {
            // Descarta la más antigua (pestañas abandonadas).
            claves.remove(claves.keySet().iterator().next());
        }
        claves.put(clave, token);
    }

    /** true si la clave fue emitida en esta sesión para ese token QR. */
    synchronized boolean esValida(String clave, String token) {
        return clave != null && token != null && token.equals(claves.get(clave));
    }

    /** Se llama cuando el pago ya quedó registrado: la clave no se puede reutilizar. */
    synchronized void consumir(String clave) {
        claves.remove(clave);
    }
}

package ec.edu.monster.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class ApiMovilServletTest {

    private static final String TOKEN = "3f1c9a2e-5b7d-4e8a-9c6f-1a2b3c4d5e6f";

    @Test
    void extraeTokenDeTodosLosFormatosDeQR() {
        assertEquals(TOKEN, ApiMovilServlet.extraerToken("EUREKABANK|PAY|" + TOKEN));
        assertEquals(TOKEN, ApiMovilServlet.extraerToken("https://abc.ngrok-free.dev/EurekaBankMashup/pago/qr?token=" + TOKEN));
        assertEquals(TOKEN, ApiMovilServlet.extraerToken("  " + TOKEN.toUpperCase() + " "));
    }

    @Test
    void rechazaContenidoSinToken() {
        assertNull(ApiMovilServlet.extraerToken(null));
        assertNull(ApiMovilServlet.extraerToken("hola"));
        assertNull(ApiMovilServlet.extraerToken("EUREKABANK|PAY|1234"));
    }
}

package ec.edu.monster.integration;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class URLPagoQRTest {

    @Test
    void generaUrlAbsolutaConContextoYToken() {
        assertEquals(
            "https://recycled-facedown-traction.ngrok-free.dev/EurekaBankMashup/pago/qr?token=3f1c9a2e-5b7d-4e8a-9c6f-1a2b3c4d5e6f",
            URLPagoQR.generar("https://recycled-facedown-traction.ngrok-free.dev", "/EurekaBankMashup",
                "3f1c9a2e-5b7d-4e8a-9c6f-1a2b3c4d5e6f")
        );
    }

    @Test
    void rechazaUnaUrlBaseNoAbsoluta() {
        assertThrows(IllegalArgumentException.class,
            () -> URLPagoQR.generar("localhost:8080", "/EurekaBankMashup", "token"));
    }
}

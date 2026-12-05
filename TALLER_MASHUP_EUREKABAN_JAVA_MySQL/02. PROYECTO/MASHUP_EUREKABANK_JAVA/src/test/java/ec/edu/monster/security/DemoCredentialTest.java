package ec.edu.monster.security;

import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;
import static org.junit.jupiter.api.Assertions.*;

class DemoCredentialTest {
    @Test void losHashesDelScriptDeDatosCorrespondenALasClavesDocumentadas() {
        assertTrue(BCrypt.checkpw("Eureka123*", "$2a$12$t06o5VFGq.s3bXURDtfU9eoRn1HnKw1dqXWA0J232dirYVoe6UMg2"));
        assertTrue(BCrypt.checkpw("Admin123*", "$2a$12$cGAYl2u828P18FmButuoJ.66YsY0g06xi24LPTH7kElRxWrVUNwYO"));
    }
}

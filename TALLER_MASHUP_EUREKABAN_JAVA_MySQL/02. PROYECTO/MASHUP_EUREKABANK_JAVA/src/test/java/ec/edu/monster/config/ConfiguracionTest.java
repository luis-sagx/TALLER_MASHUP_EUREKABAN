package ec.edu.monster.config;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConfiguracionTest {

    private static Map<String, String> leer(String contenido) throws IOException {
        return Configuracion.leer(new ByteArrayInputStream(contenido.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void leeClavesValoresYIgnoraComentarios() throws IOException {
        Map<String, String> env = leer("""
            ﻿# comentario
            EUREKA_DB_URL=jdbc:mysql://host:3306/db?useSSL=true&serverTimezone=UTC

            EUREKA_DB_USER = eureka_app
            export EUREKA_DB_PASSWORD="clave con = y espacios"
            OTRA='simple'
            linea sin igual
            """);

        assertEquals("jdbc:mysql://host:3306/db?useSSL=true&serverTimezone=UTC", env.get("EUREKA_DB_URL"));
        assertEquals("eureka_app", env.get("EUREKA_DB_USER"));
        assertEquals("clave con = y espacios", env.get("EUREKA_DB_PASSWORD"));
        assertEquals("simple", env.get("OTRA"));
        assertEquals(4, env.size());
    }
}

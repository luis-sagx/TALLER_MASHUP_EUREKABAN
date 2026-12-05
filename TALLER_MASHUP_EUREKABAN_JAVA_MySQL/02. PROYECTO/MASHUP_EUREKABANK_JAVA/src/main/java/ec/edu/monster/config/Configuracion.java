package ec.edu.monster.config;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Valores de configuración (credenciales de la BD), buscados en este orden:
 *
 *  1. Propiedad de la JVM:      -DEUREKA_DB_URL=...
 *  2. Variable de entorno:      EUREKA_DB_URL (p. ej. con setx)
 *  3. Archivo .env del proyecto (copiado por Maven a la app al compilar,
 *     o .env en la carpeta desde la que se ejecuta)
 *
 * El .env nunca se sube a Git (está en .gitignore). Ver .env.example.
 */
public final class Configuracion {

    private static final Logger LOG = Logger.getLogger(Configuracion.class.getName());
    private static final Map<String, String> ENV_ARCHIVO = cargarEnv();

    private Configuracion() {
    }

    /** Valor de la variable o null si no está definida en ningún lado. */
    public static String valor(String nombre) {
        String valor = System.getProperty(nombre);
        if (vacio(valor)) {
            valor = System.getenv(nombre);
        }
        if (vacio(valor)) {
            valor = ENV_ARCHIVO.get(nombre);
        }
        return vacio(valor) ? null : valor.trim();
    }

    private static boolean vacio(String valor) {
        return valor == null || valor.isBlank();
    }

    private static Map<String, String> cargarEnv() {
        // Dentro de la app (WEB-INF/classes/.env o target/classes/.env)
        try (InputStream in = Configuracion.class.getClassLoader().getResourceAsStream(".env")) {
            if (in != null) {
                return leer(in);
            }
        } catch (IOException e) {
            LOG.log(Level.WARNING, "No se pudo leer el .env empaquetado", e);
        }
        // En la carpeta desde la que se ejecuta (p. ej. mvnw exec:java en la raíz del proyecto)
        Path local = Path.of(".env");
        if (Files.isRegularFile(local)) {
            try (InputStream in = Files.newInputStream(local)) {
                return leer(in);
            } catch (IOException e) {
                LOG.log(Level.WARNING, "No se pudo leer el archivo .env", e);
            }
        }
        return Collections.emptyMap();
    }

    /** Formato: CLAVE=valor por línea; '#' para comentarios; comillas opcionales. */
    static Map<String, String> leer(InputStream in) throws IOException {
        Map<String, String> valores = new HashMap<>();
        BufferedReader lector = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        String linea;
        while ((linea = lector.readLine()) != null) {
            linea = linea.strip();
            if (linea.startsWith("﻿")) {
                linea = linea.substring(1);               // BOM que agrega el Bloc de notas
            }
            int igual = linea.indexOf('=');
            if (linea.isEmpty() || linea.startsWith("#") || igual <= 0) {
                continue;
            }
            String clave = linea.substring(0, igual).strip();
            if (clave.startsWith("export ")) {
                clave = clave.substring("export ".length()).strip();
            }
            valores.put(clave, quitarComillas(linea.substring(igual + 1).strip()));
        }
        return valores;
    }

    private static String quitarComillas(String valor) {
        boolean dobles = valor.length() >= 2 && valor.startsWith("\"") && valor.endsWith("\"");
        boolean simples = valor.length() >= 2 && valor.startsWith("'") && valor.endsWith("'");
        return (dobles || simples) ? valor.substring(1, valor.length() - 1) : valor;
    }
}

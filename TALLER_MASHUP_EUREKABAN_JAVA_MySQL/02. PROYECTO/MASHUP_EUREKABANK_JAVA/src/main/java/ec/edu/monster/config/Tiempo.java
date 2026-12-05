package ec.edu.monster.config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Fecha y hora de la aplicación, siempre en la zona de Ecuador.
 * Así las fechas no dependen de la zona del servidor (RDS y Docker usan UTC).
 */
public final class Tiempo {

    public static final ZoneId ZONA = ZoneId.of("America/Guayaquil");

    private Tiempo() {
    }

    public static LocalDateTime ahora() {
        return LocalDateTime.now(ZONA);
    }

    public static LocalDate hoy() {
        return LocalDate.now(ZONA);
    }
}

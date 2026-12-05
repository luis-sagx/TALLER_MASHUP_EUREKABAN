package ec.edu.monster.service;

import ec.edu.monster.config.JpaUtil;
import ec.edu.monster.model.Agencia;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Casos MAP02, MAP03, MAP04 y MAP12 del taller contra MySQL (requiere 06_agencias.sql).
 * Modifica datos: solo con  mvnw test -DpruebasBD=true  sobre una BD de prueba.
 */
class AgenciaIntegracionTest {

    private final AgenciaService servicio = new AgenciaService();

    @BeforeAll
    static void verificarEntorno() {
        Assumptions.assumeTrue(Boolean.getBoolean("pruebasBD"),
            "Pruebas de BD desactivadas (use -DpruebasBD=true)");
    }

    private List<String> codigosDisponibles() {
        return servicio.obtenerAgenciasDisponibles().stream().map(Agencia::getCodigo).toList();
    }

    @Test
    void map02_recuperaLasAgenciasActivasOrdenadasPorNombre() {
        List<Agencia> agencias = servicio.obtenerAgenciasDisponibles();
        assertTrue(agencias.size() >= 5);
        assertTrue(codigosDisponibles().containsAll(List.of("AGE001", "AGE002", "AGE003", "AGE004", "AGE005")));
        List<String> nombres = agencias.stream().map(Agencia::getNombre).toList();
        assertEquals(nombres.stream().sorted().toList(), nombres);
    }

    @Test
    void map04_agenciaInactivaNoAparece() {
        assertFalse(codigosDisponibles().contains("AGE900"));
    }

    @Test
    void map12_coordenadasInvalidasSeExcluyen() {
        assertFalse(codigosDisponibles().contains("AGE901"));
    }

    @Test
    void map03_nuevaAgenciaApareceAlConsultarDeNuevo() {
        assertFalse(codigosDisponibles().contains("AGE777"));
        ejecutarSql("INSERT INTO agencias (codigo, nombre, direccion, ciudad, provincia, latitud, longitud) " +
                    "VALUES ('AGE777', 'Agencia de prueba MAP03', 'Prueba', 'Quito', 'Pichincha', -0.2, -78.5)");
        try {
            assertTrue(codigosDisponibles().contains("AGE777"));
        } finally {
            ejecutarSql("DELETE FROM agencias WHERE codigo = 'AGE777'");
        }
    }

    private static void ejecutarSql(String sql) {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            em.createNativeQuery(sql).executeUpdate();
            em.getTransaction().commit();
        } finally {
            em.close();
        }
    }
}

package ec.edu.monster.service;

import ec.edu.monster.model.Agencia;
import ec.edu.monster.repository.AgenciaRepository;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Reglas de AgenciaService sin base de datos (repositorio simulado). */
class AgenciaServiceTest {

    private static Agencia agencia(String codigo, String lat, String lon) {
        Agencia a = new Agencia();
        a.setCodigo(codigo);
        a.setNombre("Agencia " + codigo);
        a.setEstado("ACTIVA");
        a.setLatitud(lat == null ? null : new BigDecimal(lat));
        a.setLongitud(lon == null ? null : new BigDecimal(lon));
        return a;
    }

    private static AgenciaService servicioCon(Agencia... agencias) {
        return new AgenciaService(new AgenciaRepository() {
            @Override
            public List<Agencia> listarAgenciasActivas() {
                return List.of(agencias);
            }
        });
    }

    @Test
    void map12_excluyeCoordenadasFueraDeRangoONulas() {
        AgenciaService servicio = servicioCon(
            agencia("OK1", "-0.220164", "-78.512327"),
            agencia("LAT", "123.4567890", "-78.5"),
            agencia("LON", "-0.2", "-180.0000001"),
            agencia("NUL", null, "-78.5"),
            agencia("BORDE", "-90", "180")
        );

        List<String> codigos = servicio.obtenerAgenciasDisponibles().stream()
            .map(Agencia::getCodigo).toList();

        assertEquals(List.of("OK1", "BORDE"), codigos);
    }

    @Test
    void sinAgenciasDevuelveListaVacia() {
        assertTrue(servicioCon().obtenerAgenciasDisponibles().isEmpty());
    }
}

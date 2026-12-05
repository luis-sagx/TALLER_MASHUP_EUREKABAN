package ec.edu.monster.service;

import ec.edu.monster.model.Agencia;
import ec.edu.monster.repository.AgenciaRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.logging.Logger;

/**
 * Reglas de negocio de las agencias:
 *  - solo agencias ACTIVAS (MAP04);
 *  - con latitud en [-90, 90] y longitud en [-180, 180];
 *  - las que tienen coordenadas inválidas se excluyen y se registran en el log (MAP12).
 */
public class AgenciaService {

    private static final Logger LOG = Logger.getLogger(AgenciaService.class.getName());

    private static final BigDecimal LAT_MAX = BigDecimal.valueOf(90);
    private static final BigDecimal LON_MAX = BigDecimal.valueOf(180);

    private final AgenciaRepository repository;

    public AgenciaService() {
        this(new AgenciaRepository());
    }

    public AgenciaService(AgenciaRepository repository) {
        this.repository = repository;
    }

    public List<Agencia> obtenerAgenciasDisponibles() {
        return repository.listarAgenciasActivas().stream()
            .filter(this::tieneCoordenadasValidas)
            .toList();
    }

    private boolean tieneCoordenadasValidas(Agencia a) {
        boolean valida = enRango(a.getLatitud(), LAT_MAX) && enRango(a.getLongitud(), LON_MAX);
        if (!valida) {
            LOG.warning("Agencia " + a.getCodigo() + " excluida del mapa: coordenadas inválidas ("
                + a.getLatitud() + ", " + a.getLongitud() + ")");
        }
        return valida;
    }

    private static boolean enRango(BigDecimal valor, BigDecimal maximo) {
        return valor != null && valor.abs().compareTo(maximo) <= 0;
    }
}

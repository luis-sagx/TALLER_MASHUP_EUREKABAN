package ec.edu.monster.service;

import ec.edu.monster.config.JpaUtil;
import ec.edu.monster.config.Configuracion;
import ec.edu.monster.integration.QRGenerator;
import ec.edu.monster.integration.URLPagoQR;
import ec.edu.monster.model.CodigoQR;
import ec.edu.monster.model.Establecimiento;
import ec.edu.monster.repository.CodigoQRRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/** Crea, valida y dibuja los códigos QR de los establecimientos. */
public class QRService {

    private static final String ACTIVO = "ACTIVO";

    private static final Pattern FORMATO_UUID = Pattern.compile(
        "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"
    );

    private final CodigoQRRepository repositorio = new CodigoQRRepository();
    private final QRGenerator generador = new QRGenerator();

    public static boolean esTokenValido(String token) {
        return token != null && FORMATO_UUID.matcher(token).matches();
    }

    /** Genera un nuevo QR (token UUID aleatorio) para un establecimiento ACTIVO. */
    public Long generarCodigo(Long idEstablecimiento) {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            em.getTransaction().begin();

            Establecimiento establecimiento = em.find(Establecimiento.class, idEstablecimiento);
            if (establecimiento == null || !ACTIVO.equals(establecimiento.getEstado())) {
                throw new IllegalArgumentException("Establecimiento no disponible");
            }

            CodigoQR qr = new CodigoQR();
            qr.setEstablecimiento(establecimiento);
            qr.setToken(UUID.randomUUID().toString());
            qr.setEstado(ACTIVO);
            em.persist(qr);

            em.getTransaction().commit();
            return qr.getIdQR();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    /**
     * Devuelve el QR solo si existe, está activo, no ha expirado y su
     * establecimiento está activo (pruebas QR01-QR04 y QR11).
     */
    public Optional<CodigoQR> buscarVigente(String token) {
        if (!esTokenValido(token)) {
            return Optional.empty();
        }
        return repositorio.buscarPorToken(token)
            .filter(CodigoQR::estaVigente)
            .filter(qr -> ACTIVO.equals(qr.getEstablecimiento().getEstado()));
    }

    /** QR vigentes (activos y no expirados) para mostrarlos al admin. */
    public List<CodigoQR> listarVigentes() {
        return repositorio.listarActivos().stream()
            .filter(CodigoQR::estaVigente)
            .toList();
    }

    /** Imagen PNG del QR, o vacío si no existe o no está activo. */
    public Optional<byte[]> generarImagen(Long idQR, String contexto) {
        String urlBase = Configuracion.valor("EUREKA_PUBLIC_BASE_URL");
        if (urlBase == null) {
            throw new IllegalStateException(
                "Configure EUREKA_PUBLIC_BASE_URL en el archivo .env con la URL pública del túnel.");
        }
        return repositorio.buscarPorId(idQR)
            .filter(qr -> ACTIVO.equals(qr.getEstado()))
            .map(qr -> generador.generarQR(URLPagoQR.generar(urlBase, contexto, qr.getToken())));
    }
}

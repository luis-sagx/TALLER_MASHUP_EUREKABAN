package ec.edu.monster.config;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.util.HashMap;
import java.util.Map;
import org.hibernate.jpa.HibernatePersistenceProvider;

/**
 * Crea una sola EntityManagerFactory por aplicación.
 *
 * Las credenciales NO están en persistence.xml: se leen con Configuracion
 * (propiedad -D, variable de entorno o archivo .env, en ese orden).
 *
 * Se usa HibernatePersistenceProvider directamente en lugar de
 * Persistence.createEntityManagerFactory(): en Payara 7 este último consulta primero
 * a EclipseLink (el proveedor del servidor), que falla con esta unidad en vez de ignorarla.
 */
public class JpaUtil {

    private static final EntityManagerFactory FACTORY = crearFactory();

    private static EntityManagerFactory crearFactory() {
        EntityManagerFactory emf = new HibernatePersistenceProvider()
            .createEntityManagerFactory("EurekaBankPU", configuracionExterna());
        if (emf == null) {
            throw new IllegalStateException("No se encontró la unidad de persistencia EurekaBankPU");
        }
        return emf;
    }

    private JpaUtil() {
    }

    private static Map<String, String> configuracionExterna() {
        Map<String, String> props = new HashMap<>();
        // En persistence.xml están desactivados para la copia que crea Payara 7 (ver comentario allí).
        props.put("hibernate.hbm2ddl.auto", "validate");
        props.put("hibernate.boot.allow_jdbc_metadata_access", "true");
        agregar(props, "jakarta.persistence.jdbc.url", "EUREKA_DB_URL");
        agregar(props, "jakarta.persistence.jdbc.user", "EUREKA_DB_USER");
        agregar(props, "jakarta.persistence.jdbc.password", "EUREKA_DB_PASSWORD");
        return props;
    }

    private static void agregar(Map<String, String> props, String propiedadJpa, String variable) {
        String valor = Configuracion.valor(variable);
        if (valor != null) {
            props.put(propiedadJpa, valor);
        }
    }

    public static EntityManager getEntityManager() {
        return FACTORY.createEntityManager();
    }

    public static void close() {
        if (FACTORY.isOpen()) {
            FACTORY.close();
        }
    }
}

package ec.edu.monster.config;
import jakarta.persistence.EntityManager;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class PersistenceBootstrap implements ServletContextListener {
    @Override public void contextInitialized(ServletContextEvent event) {
        try (EntityManager em=JpaUtil.getEntityManager()) {
            em.createQuery("select count(c) from Cliente c", Long.class).getSingleResult();
            event.getServletContext().log("Hibernate inicializado; conexión y esquema verificados.");
        } catch(RuntimeException e) {
            event.getServletContext().log("No se pudo iniciar JPA. Revisa MySQL y EUREKA_DB_URL/USER/PASSWORD.",e);
            throw new IllegalStateException("EurekaBank requiere MySQL disponible para iniciar.",e);
        }
    }
    @Override public void contextDestroyed(ServletContextEvent event) { JpaUtil.close(); }
}

package ec.edu.monster.repository;

import ec.edu.monster.config.JpaUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.util.function.Function;

public class JpaUnitOfWork implements UnitOfWork {

    @Override
    public <T> T transaction(Function<EntityManager, T> action) {
        EntityManager em = JpaUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            T result = action.apply(em);
            tx.commit();
            return result;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    @Override
    public <T> T read(Function<EntityManager, T> action) {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return action.apply(em);
        } finally {
            em.close();
        }
    }
}

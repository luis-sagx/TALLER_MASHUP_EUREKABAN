package ec.edu.monster.repository;

import ec.edu.monster.config.JpaUtil;
import ec.edu.monster.model.Agencia;
import jakarta.persistence.EntityManager;
import java.util.List;

public class AgenciaRepository {

    public List<Agencia> listarAgenciasActivas() {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.createQuery(
                "SELECT a FROM Agencia a " +
                "WHERE a.estado = :estado " +
                "ORDER BY a.nombre",
                Agencia.class
            )
            .setParameter("estado", "ACTIVA")
            .getResultList();
        } finally {
            em.close();
        }
    }

    public Agencia buscarPorId(Long id) {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.find(Agencia.class, id);
        } finally {
            em.close();
        }
    }
}

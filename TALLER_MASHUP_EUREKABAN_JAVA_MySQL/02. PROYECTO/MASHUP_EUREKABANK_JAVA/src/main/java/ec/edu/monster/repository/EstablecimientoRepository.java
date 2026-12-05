package ec.edu.monster.repository;

import ec.edu.monster.config.JpaUtil;
import ec.edu.monster.model.Establecimiento;
import jakarta.persistence.EntityManager;
import java.util.List;

public class EstablecimientoRepository {

    public Establecimiento buscarPorId(Long idEstablecimiento) {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.find(Establecimiento.class, idEstablecimiento);
        } finally {
            em.close();
        }
    }

    public List<Establecimiento> listarActivos() {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.createQuery(
                "SELECT e FROM Establecimiento e " +
                "WHERE e.estado = 'ACTIVO' ORDER BY e.nombre",
                Establecimiento.class
            ).getResultList();
        } finally {
            em.close();
        }
    }
}

package ec.edu.monster.repository;

import ec.edu.monster.config.JpaUtil;
import ec.edu.monster.model.CodigoQR;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;

public class CodigoQRRepository {

    public Optional<CodigoQR> buscarPorId(Long idQR) {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return Optional.ofNullable(em.find(CodigoQR.class, idQR));
        } finally {
            em.close();
        }
    }

    /** Busca el QR por token, con su establecimiento ya cargado. */
    public Optional<CodigoQR> buscarPorToken(String token) {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.createQuery(
                "SELECT q FROM CodigoQR q " +
                "JOIN FETCH q.establecimiento " +
                "WHERE q.token = :token",
                CodigoQR.class
            )
            .setParameter("token", token)
            .getResultStream()
            .findFirst();
        } finally {
            em.close();
        }
    }

    /** QR activos de comercios activos, con su establecimiento (panel del admin). */
    public List<CodigoQR> listarActivos() {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.createQuery(
                "SELECT q FROM CodigoQR q " +
                "JOIN FETCH q.establecimiento e " +
                "WHERE q.estado = 'ACTIVO' AND e.estado = 'ACTIVO' " +
                "ORDER BY e.nombre, q.idQR",
                CodigoQR.class
            ).getResultList();
        } finally {
            em.close();
        }
    }

    public List<CodigoQR> listarPorEstablecimiento(Long idEstablecimiento) {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.createQuery(
                "SELECT q FROM CodigoQR q " +
                "WHERE q.establecimiento.idEstablecimiento = :id " +
                "ORDER BY q.fechaCreacion DESC",
                CodigoQR.class
            )
            .setParameter("id", idEstablecimiento)
            .getResultList();
        } finally {
            em.close();
        }
    }
}

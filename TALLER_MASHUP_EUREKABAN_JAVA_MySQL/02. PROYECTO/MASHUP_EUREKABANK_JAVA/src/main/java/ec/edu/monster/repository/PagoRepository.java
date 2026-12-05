package ec.edu.monster.repository;

import ec.edu.monster.config.JpaUtil;
import ec.edu.monster.model.Pago;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;

public class PagoRepository {

    public List<Pago> listarPorCliente(Long idCliente) {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.createQuery(
                "SELECT p FROM Pago p " +
                "JOIN FETCH p.establecimiento " +
                "WHERE p.cliente.idCliente = :id " +
                "ORDER BY p.fechaPago DESC",
                Pago.class
            )
            .setParameter("id", idCliente)
            .getResultList();
        } finally {
            em.close();
        }
    }

    /** Todos los pagos, con cliente, comercio y cuenta de origen (vista del admin). */
    public List<Pago> listarTodos() {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.createQuery(
                "SELECT p FROM Pago p " +
                "JOIN FETCH p.cliente " +
                "JOIN FETCH p.establecimiento " +
                "JOIN FETCH p.cuentaOrigen " +
                "ORDER BY p.fechaPago DESC, p.idPago DESC",
                Pago.class
            ).getResultList();
        } finally {
            em.close();
        }
    }

    /** Comprobante de cualquier cliente (solo para el admin). */
    public Optional<Pago> buscarPorReferencia(String referencia) {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.createQuery(
                "SELECT p FROM Pago p " +
                "JOIN FETCH p.cliente " +
                "JOIN FETCH p.establecimiento " +
                "JOIN FETCH p.cuentaOrigen " +
                "WHERE p.referencia = :referencia",
                Pago.class
            )
            .setParameter("referencia", referencia)
            .getResultStream()
            .findFirst();
        } finally {
            em.close();
        }
    }

    /**
     * Comprobante: se lee siempre de la BD y solo si el pago pertenece al
     * cliente autenticado y está CONFIRMADO (prueba QR16).
     */
    public Optional<Pago> buscarComprobante(String referencia, Long idCliente) {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.createQuery(
                "SELECT p FROM Pago p " +
                "JOIN FETCH p.cliente " +
                "JOIN FETCH p.establecimiento " +
                "JOIN FETCH p.cuentaOrigen " +
                "WHERE p.referencia = :referencia " +
                "AND p.cliente.idCliente = :cliente " +
                "AND p.estado = 'CONFIRMADO'",
                Pago.class
            )
            .setParameter("referencia", referencia)
            .setParameter("cliente", idCliente)
            .getResultStream()
            .findFirst();
        } finally {
            em.close();
        }
    }
}

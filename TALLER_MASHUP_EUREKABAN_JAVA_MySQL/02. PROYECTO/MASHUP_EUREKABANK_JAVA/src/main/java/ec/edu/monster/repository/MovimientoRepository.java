package ec.edu.monster.repository;
import ec.edu.monster.model.Movimiento;
import jakarta.persistence.EntityManager;
import java.util.List;
public class MovimientoRepository {
    public void guardar(EntityManager em, Movimiento movimiento) { em.persist(movimiento); }
    public List<Movimiento> listarPorCliente(EntityManager em, Long clienteId) {
        return em.createQuery("select m from Movimiento m join fetch m.cuenta c where c.cliente.idCliente = :cliente order by m.fecha desc", Movimiento.class)
                .setParameter("cliente", clienteId).setMaxResults(100).getResultList();
    }
    public List<Movimiento> listarPorCuenta(EntityManager em, Long cuentaId) {
        return em.createQuery("select m from Movimiento m where m.cuenta.idCuenta = :cuenta order by m.fecha desc", Movimiento.class)
                .setParameter("cuenta", cuentaId).setMaxResults(100).getResultList();
    }
}

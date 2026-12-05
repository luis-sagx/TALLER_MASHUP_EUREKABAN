package ec.edu.monster.repository;
import ec.edu.monster.model.Cuenta;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
public class CuentaRepository {
    private static final String CUENTA = "cuenta";
    private static final String CLIENTE = "cliente";
    public Optional<Cuenta> buscarPorIdDeCliente(EntityManager em, Long cuentaId, Long clienteId) {
        return em.createQuery("select c from Cuenta c where c.idCuenta = :cuenta and c.cliente.idCliente = :cliente", Cuenta.class)
                .setParameter(CUENTA, cuentaId).setParameter(CLIENTE, clienteId).getResultStream().findFirst();
    }
    public Optional<Cuenta> buscarBloqueadaPorIdDeCliente(EntityManager em, Long cuentaId, Long clienteId) {
        return em.createQuery("select c from Cuenta c where c.idCuenta = :cuenta and c.cliente.idCliente = :cliente", Cuenta.class)
                .setParameter(CUENTA, cuentaId).setParameter(CLIENTE, clienteId)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultStream().findFirst();
    }
    public List<Cuenta> listarPorCliente(EntityManager em, Long clienteId) {
        return em.createQuery("select c from Cuenta c where c.cliente.idCliente = :cliente order by c.idCuenta", Cuenta.class)
                .setParameter(CLIENTE, clienteId).getResultList();
    }
    /** Devuelve la instancia administrada por JPA (la que se debe seguir usando). */
    public Cuenta guardar(EntityManager em, Cuenta cuenta) { return em.merge(cuenta); }
}

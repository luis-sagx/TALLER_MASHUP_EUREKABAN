package ec.edu.monster.repository;
import ec.edu.monster.model.Cliente;
import jakarta.persistence.EntityManager;
import java.util.Optional;
public class ClienteRepository {
    public Optional<Cliente> buscarPorId(EntityManager em, Long id) { return Optional.ofNullable(em.find(Cliente.class, id)); }
}

package ec.edu.monster.repository;
import ec.edu.monster.model.Usuario;
import jakarta.persistence.EntityManager;
import java.util.Optional;
public class UsuarioRepository {
    public Optional<Usuario> buscarPorUsername(EntityManager em, String username) {
        return em.createQuery("select u from Usuario u join fetch u.cliente where lower(u.username) = lower(:username)", Usuario.class)
                .setParameter("username", username).getResultStream().findFirst();
    }
}

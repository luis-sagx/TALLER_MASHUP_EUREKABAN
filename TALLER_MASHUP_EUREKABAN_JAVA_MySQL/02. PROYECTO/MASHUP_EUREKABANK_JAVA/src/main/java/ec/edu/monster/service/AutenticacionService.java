package ec.edu.monster.service;
import ec.edu.monster.model.Usuario;
import ec.edu.monster.repository.JpaUnitOfWork;
import ec.edu.monster.repository.UnitOfWork;
import ec.edu.monster.repository.UsuarioRepository;
import org.mindrot.jbcrypt.BCrypt;
import java.util.Optional;
public class AutenticacionService {
    private final UnitOfWork unidad;
    private final UsuarioRepository usuarios;
    public AutenticacionService() { this(new JpaUnitOfWork(), new UsuarioRepository()); }
    public AutenticacionService(UnitOfWork unidad, UsuarioRepository usuarios) { this.unidad=unidad; this.usuarios=usuarios; }
    public Optional<Usuario> autenticar(String username, String clave) {
        if (username==null || username.isBlank() || clave==null || clave.isBlank()) return Optional.empty();
        return unidad.read(em -> usuarios.buscarPorUsername(em,username.trim())
                .filter(Usuario::isActivo).filter(u -> comprobar(clave,u.getPasswordHash())));
    }
    private boolean comprobar(String clave,String hash) {
        if(hash==null || hash.isBlank()) return false;
        try { return BCrypt.checkpw(clave,hash); } catch(IllegalArgumentException e) { return false; }
    }
}

package ec.edu.monster.service;
import ec.edu.monster.model.Cliente;
import ec.edu.monster.repository.ClienteRepository;
import ec.edu.monster.repository.JpaUnitOfWork;
import ec.edu.monster.repository.UnitOfWork;
public class ClienteService {
    private final UnitOfWork unidad;
    private final ClienteRepository clientes;
    public ClienteService() { this(new JpaUnitOfWork(), new ClienteRepository()); }
    public ClienteService(UnitOfWork unidad, ClienteRepository clientes) { this.unidad=unidad; this.clientes=clientes; }
    public Cliente obtenerPorId(Long id) { return unidad.read(em -> clientes.buscarPorId(em,id).orElseThrow(() -> new IllegalArgumentException("No se encontró el cliente."))); }
}

package ec.edu.monster.service;
import ec.edu.monster.model.Movimiento;
import ec.edu.monster.repository.JpaUnitOfWork;
import ec.edu.monster.repository.MovimientoRepository;
import ec.edu.monster.repository.UnitOfWork;
import java.util.List;
public class MovimientoService {
    private final UnitOfWork unidad;
    private final MovimientoRepository movimientos;
    public MovimientoService() { this(new JpaUnitOfWork(), new MovimientoRepository()); }
    public MovimientoService(UnitOfWork unidad, MovimientoRepository movimientos) { this.unidad=unidad; this.movimientos=movimientos; }
    public List<Movimiento> listarPorCliente(Long clienteId) { return unidad.read(em -> movimientos.listarPorCliente(em,clienteId)); }
}

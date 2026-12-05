package ec.edu.monster.service;

import ec.edu.monster.model.Cliente;
import ec.edu.monster.model.Cuenta;
import ec.edu.monster.model.Movimiento;
import ec.edu.monster.repository.CuentaRepository;
import ec.edu.monster.repository.MovimientoRepository;
import ec.edu.monster.repository.UnitOfWork;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

class CuentaServiceTest {
    @Test
    void retiroValidoActualizaSaldoYRegistraMovimiento() {
        Cuenta cuenta = cuenta("100.00");
        FakeCuentaRepository cuentas = new FakeCuentaRepository(cuenta);
        FakeMovimientoRepository movimientos = new FakeMovimientoRepository();
        CuentaService service = new CuentaService(new FakeUnitOfWork(), cuentas, movimientos);

        service.retirar(1L, 7L, new BigDecimal("25.00"));

        assertEquals(new BigDecimal("75.00"), cuenta.getSaldo());
        assertEquals(1, movimientos.guardados.size());
        assertEquals("RETIRO", movimientos.guardados.getFirst().getTipo());
        assertEquals(new BigDecimal("75.00"), movimientos.guardados.getFirst().getSaldoResultante());
    }

    @Test
    void depositoActualizaSaldoYRegistraMovimiento() {
        Cuenta cuenta = cuenta("100.00");
        FakeMovimientoRepository movimientos = new FakeMovimientoRepository();
        new CuentaService(new FakeUnitOfWork(), new FakeCuentaRepository(cuenta), movimientos)
                .depositar(1L, 7L, new BigDecimal("50.00"));

        assertEquals(new BigDecimal("150.00"), cuenta.getSaldo());
        assertEquals("DEPOSITO", movimientos.guardados.getFirst().getTipo());
    }

    @Test
    void rechazaRetiroMayorAlSaldoSinGuardarMovimiento() {
        Cuenta cuenta = cuenta("10.00");
        FakeMovimientoRepository movimientos = new FakeMovimientoRepository();
        CuentaService service = new CuentaService(new FakeUnitOfWork(), new FakeCuentaRepository(cuenta), movimientos);

        BigDecimal masQueElSaldo = new BigDecimal("10.01");
        assertThrows(IllegalArgumentException.class, () -> service.retirar(1L, 7L, masQueElSaldo));
        assertEquals(new BigDecimal("10.00"), cuenta.getSaldo());
        assertTrue(movimientos.guardados.isEmpty());
    }

    @Test
    void rechazaCuentaInactivaYMontosNoPositivos() {
        Cuenta cuenta = cuenta("10.00");
        cuenta.setEstado("INACTIVA");
        CuentaService service = new CuentaService(new FakeUnitOfWork(), new FakeCuentaRepository(cuenta), new FakeMovimientoRepository());

        assertThrows(IllegalArgumentException.class, () -> service.depositar(1L, 7L, BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class, () -> service.depositar(1L, 7L, BigDecimal.ZERO));
        BigDecimal negativo = new BigDecimal("-1.00");
        assertThrows(IllegalArgumentException.class, () -> service.depositar(1L, 7L, negativo));
    }

    private static Cuenta cuenta(String saldo) {
        Cliente cliente = new Cliente(); cliente.setIdCliente(7L);
        Cuenta cuenta = new Cuenta(); cuenta.setIdCuenta(1L); cuenta.setCliente(cliente);
        cuenta.setNumeroCuenta("22000012345"); cuenta.setSaldo(new BigDecimal(saldo));
        cuenta.setMoneda("USD"); cuenta.setEstado("ACTIVA"); cuenta.setTipo("AHORROS");
        return cuenta;
    }

    private static class FakeUnitOfWork implements UnitOfWork {
        @Override public <T> T transaction(Function<EntityManager, T> action) { return action.apply(null); }
        @Override public <T> T read(Function<EntityManager, T> action) { return action.apply(null); }
    }
    private static class FakeCuentaRepository extends CuentaRepository {
        private final Cuenta cuenta;
        FakeCuentaRepository(Cuenta cuenta) { this.cuenta = cuenta; }
        @Override public Optional<Cuenta> buscarPorIdDeCliente(EntityManager em, Long cuentaId, Long clienteId) {
            return cuenta.getIdCuenta().equals(cuentaId) && cuenta.getCliente().getIdCliente().equals(clienteId)
                    ? Optional.of(cuenta) : Optional.empty();
        }
        @Override public Optional<Cuenta> buscarBloqueadaPorIdDeCliente(EntityManager em, Long cuentaId, Long clienteId) {
            return buscarPorIdDeCliente(em, cuentaId, clienteId);
        }
        @Override public List<Cuenta> listarPorCliente(EntityManager em, Long clienteId) { return List.of(cuenta); }
        @Override public Cuenta guardar(EntityManager em, Cuenta cuenta) { return cuenta; }
    }
    private static class FakeMovimientoRepository extends MovimientoRepository {
        private final java.util.ArrayList<Movimiento> guardados = new java.util.ArrayList<>();
        @Override public void guardar(EntityManager em, Movimiento movimiento) { guardados.add(movimiento); }
    }
}

package ec.edu.monster.service;

import ec.edu.monster.model.Cuenta;
import ec.edu.monster.model.Movimiento;
import ec.edu.monster.repository.CuentaRepository;
import ec.edu.monster.repository.JpaUnitOfWork;
import ec.edu.monster.repository.MovimientoRepository;
import ec.edu.monster.repository.UnitOfWork;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

public class CuentaService {
    private final UnitOfWork unidad;
    private final CuentaRepository cuentas;
    private final MovimientoRepository movimientos;
    public CuentaService() { this(new JpaUnitOfWork(), new CuentaRepository(), new MovimientoRepository()); }
    public CuentaService(UnitOfWork unidad, CuentaRepository cuentas, MovimientoRepository movimientos) {
        this.unidad = Objects.requireNonNull(unidad);
        this.cuentas = Objects.requireNonNull(cuentas);
        this.movimientos = Objects.requireNonNull(movimientos);
    }
    public List<Cuenta> listarPorCliente(Long clienteId) { return unidad.read(em -> cuentas.listarPorCliente(em, clienteId)); }
    public Cuenta obtenerCuentaCliente(Long cuentaId, Long clienteId) {
        return unidad.read(em -> cuentas.buscarPorIdDeCliente(em, cuentaId, clienteId)
                .orElseThrow(() -> new IllegalArgumentException("La cuenta no existe o no pertenece al cliente.")));
    }
    public void depositar(Long cuentaId, Long clienteId, BigDecimal monto) { operar(cuentaId, clienteId, monto, true); }
    public void retirar(Long cuentaId, Long clienteId, BigDecimal monto) { operar(cuentaId, clienteId, monto, false); }

    private void operar(Long cuentaId, Long clienteId, BigDecimal monto, boolean deposito) {
        if (monto == null || monto.signum() <= 0) throw new IllegalArgumentException("El monto debe ser mayor que cero.");
        final BigDecimal importe;
        try { importe = monto.setScale(2, RoundingMode.UNNECESSARY); }
        catch (ArithmeticException e) { throw new IllegalArgumentException("El monto admite hasta dos decimales.", e); }
        unidad.transaction(em -> {
            Cuenta cuenta = cuentas.buscarBloqueadaPorIdDeCliente(em, cuentaId, clienteId)
                    .orElseThrow(() -> new IllegalArgumentException("La cuenta no existe o no pertenece al cliente."));
            if (!"ACTIVA".equalsIgnoreCase(cuenta.getEstado())) throw new IllegalArgumentException("La cuenta está inactiva.");
            BigDecimal saldoAnterior = cuenta.getSaldo();
            if (!deposito && saldoAnterior.compareTo(importe) < 0) throw new IllegalArgumentException("Saldo insuficiente para realizar el retiro.");
            BigDecimal saldoNuevo = deposito ? saldoAnterior.add(importe) : saldoAnterior.subtract(importe);
            cuenta.setSaldo(saldoNuevo);
            cuentas.guardar(em, cuenta);
            Movimiento movimiento = new Movimiento();
            movimiento.setCuenta(cuenta);
            movimiento.setTipo(deposito ? "DEPOSITO" : "RETIRO");
            movimiento.setValor(importe);
            movimiento.setSaldoResultante(saldoNuevo);
            movimiento.setDescripcion(deposito ? "Depósito registrado por el cliente" : "Retiro registrado por el cliente");
            movimientos.guardar(em, movimiento);
            return null;
        });
    }
}

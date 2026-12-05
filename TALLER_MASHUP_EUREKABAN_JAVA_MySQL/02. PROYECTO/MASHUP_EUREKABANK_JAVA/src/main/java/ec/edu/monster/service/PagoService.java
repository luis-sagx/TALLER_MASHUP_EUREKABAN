package ec.edu.monster.service;

import ec.edu.monster.config.JpaUtil;
import ec.edu.monster.config.Tiempo;
import ec.edu.monster.model.Cliente;
import ec.edu.monster.model.CodigoQR;
import ec.edu.monster.model.Cuenta;
import ec.edu.monster.model.Establecimiento;
import ec.edu.monster.model.Movimiento;
import ec.edu.monster.model.Pago;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Reglas de negocio del pago QR (RN01-RN12 del taller).
 *
 * Excepciones:
 *  - IllegalArgumentException: datos o reglas de negocio no válidos (mensaje apto para el usuario).
 *  - IllegalStateException:    la solicitud ya fue procesada (idempotencia, RN11).
 *  - SecurityException:        la cuenta de origen no pertenece al cliente (RN05).
 */
public class PagoService {

    private static final String QR_ACTIVO = "ACTIVO";
    private static final String CUENTA_ACTIVA = "ACTIVA";
    private static final String MONEDA_HABILITADA = "USD";

    /** Máximo que cabe en DECIMAL(15,2). */
    private static final BigDecimal IMPORTE_MAXIMO = new BigDecimal("9999999999999.99");

    /** Cuentas de origen y destino ya bloqueadas para actualizar. */
    private record CuentasBloqueadas(Cuenta origen, Cuenta destino) {
    }

    /** Cuentas ACTIVAS del cliente que puede usar como origen del pago. */
    public List<Cuenta> cuentasDisponibles(Long idCliente) {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.createQuery(
                "SELECT c FROM Cuenta c " +
                "WHERE c.cliente.idCliente = :id AND c.estado = 'ACTIVA' " +
                "ORDER BY c.numeroCuenta",
                Cuenta.class
            )
            .setParameter("id", idCliente)
            .getResultList();
        } finally {
            em.close();
        }
    }

    public String procesarPago(Long idCliente, Long idCuentaOrigen, String tokenQR,
                               BigDecimal importe, String claveIdempotencia) {
        validarImporte(importe);                                         // RN08
        if (idCliente == null || idCuentaOrigen == null
                || tokenQR == null || claveIdempotencia == null) {
            throw new IllegalArgumentException("Datos del pago incompletos");
        }

        EntityManager em = JpaUtil.getEntityManager();
        try {
            em.getTransaction().begin();

            verificarNoProcesado(em, claveIdempotencia);                 // RN11
            CodigoQR qr = buscarQRVigente(em, tokenQR);                   // RN02-RN04
            Establecimiento comercio = qr.getEstablecimiento();

            CuentasBloqueadas cuentas = bloquearCuentas(em, idCuentaOrigen,
                comercio.getCuentaReceptora().getIdCuenta());
            validarCuentas(cuentas, idCliente, importe);                  // RN05-RN07, RN09, RN10

            String referencia = registrarPago(em, cuentas, idCliente, qr, importe, claveIdempotencia);

            em.getTransaction().commit();                                 // RN12: todo o nada
            return referencia;

        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            // Dos solicitudes simultáneas con la misma clave: la restricción UNIQUE
            // de MySQL rechaza la segunda. Se informa como "ya procesada".
            if (esViolacionDeUnicidad(e)) {
                throw new IllegalStateException("La solicitud ya fue procesada", e);
            }
            throw e;
        } finally {
            em.close();
        }
    }

    // ------------------------------------------------------------------ Pasos del pago

    private void verificarNoProcesado(EntityManager em, String claveIdempotencia) {
        boolean yaProcesado = !em.createQuery(
                "SELECT p.idPago FROM Pago p WHERE p.claveIdempotencia = :clave", Long.class)
            .setParameter("clave", claveIdempotencia)
            .getResultList().isEmpty();
        if (yaProcesado) {
            throw new IllegalStateException("La solicitud ya fue procesada");
        }
    }

    private CodigoQR buscarQRVigente(EntityManager em, String tokenQR) {
        CodigoQR qr = em.createQuery(
                "SELECT q FROM CodigoQR q JOIN FETCH q.establecimiento " +
                "WHERE q.token = :token", CodigoQR.class)
            .setParameter("token", tokenQR)
            .getResultStream()
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Código QR no encontrado"));

        if (!QR_ACTIVO.equals(qr.getEstado())) {
            throw new IllegalArgumentException("Código QR inactivo");
        }
        if (!qr.estaVigente()) {
            throw new IllegalArgumentException("Código QR expirado");
        }
        if (!QR_ACTIVO.equals(qr.getEstablecimiento().getEstado())) {
            throw new IllegalArgumentException("Establecimiento inactivo");
        }
        return qr;
    }

    /** Bloquea ambas cuentas en orden ascendente de id para evitar deadlocks. */
    private CuentasBloqueadas bloquearCuentas(EntityManager em, Long idOrigen, Long idDestino) {
        if (idOrigen.equals(idDestino)) {
            throw new IllegalArgumentException("Las cuentas no pueden ser iguales");
        }
        Long primero = Math.min(idOrigen, idDestino);
        Long segundo = Math.max(idOrigen, idDestino);
        Cuenta cuentaPrimera = bloquear(em, primero);
        Cuenta cuentaSegunda = bloquear(em, segundo);

        boolean origenEsPrimera = idOrigen.equals(primero);
        Cuenta origen = origenEsPrimera ? cuentaPrimera : cuentaSegunda;
        Cuenta destino = origenEsPrimera ? cuentaSegunda : cuentaPrimera;
        if (origen == null || destino == null) {
            throw new IllegalArgumentException("No se encontraron las cuentas");
        }
        return new CuentasBloqueadas(origen, destino);
    }

    private void validarCuentas(CuentasBloqueadas cuentas, Long idCliente, BigDecimal importe) {
        Cuenta origen = cuentas.origen();
        Cuenta destino = cuentas.destino();

        if (!origen.getCliente().getIdCliente().equals(idCliente)) {          // RN05
            throw new SecurityException("La cuenta no pertenece al cliente");
        }
        if (!CUENTA_ACTIVA.equals(origen.getEstado())
                || !CUENTA_ACTIVA.equals(destino.getEstado())) {              // RN06, RN07
            throw new IllegalArgumentException("Alguna cuenta está inactiva");
        }
        if (!origen.getMoneda().equals(destino.getMoneda())) {               // RN10
            throw new IllegalArgumentException("Las monedas no coinciden");
        }
        if (!MONEDA_HABILITADA.equals(origen.getMoneda())) {
            throw new IllegalArgumentException("Moneda no habilitada para este pago");
        }
        if (origen.getSaldo().compareTo(importe) < 0) {                       // RN09
            throw new IllegalArgumentException("Saldo insuficiente");
        }
    }

    /** Debita, acredita y registra el pago con sus dos movimientos. Devuelve la referencia. */
    private String registrarPago(EntityManager em, CuentasBloqueadas cuentas, Long idCliente,
                                 CodigoQR qr, BigDecimal importe, String claveIdempotencia) {
        Cuenta origen = cuentas.origen();
        Cuenta destino = cuentas.destino();
        Establecimiento comercio = qr.getEstablecimiento();

        BigDecimal saldoOrigen = origen.getSaldo().subtract(importe);
        BigDecimal saldoDestino = destino.getSaldo().add(importe);
        origen.setSaldo(saldoOrigen);
        destino.setSaldo(saldoDestino);

        String referencia = "EB-" + UUID.randomUUID();

        Pago pago = new Pago();
        pago.setReferencia(referencia);
        pago.setCliente(em.getReference(Cliente.class, idCliente));
        pago.setCuentaOrigen(origen);
        pago.setEstablecimiento(comercio);
        pago.setCodigoQR(qr);
        pago.setImporte(importe);
        pago.setMoneda(origen.getMoneda());
        pago.setEstado("CONFIRMADO");
        pago.setClaveIdempotencia(claveIdempotencia);
        pago.setFechaPago(Tiempo.ahora());
        em.persist(pago);

        em.persist(movimiento(origen, "PAGO_QR_SALIDA", importe,
            "Pago QR a " + comercio.getNombre(), saldoOrigen));
        em.persist(movimiento(destino, "PAGO_QR_ENTRADA", importe,
            "Pago recibido: " + referencia, saldoDestino));
        return referencia;
    }

    private static Movimiento movimiento(Cuenta cuenta, String tipo, BigDecimal valor,
                                         String descripcion, BigDecimal saldoResultante) {
        Movimiento m = new Movimiento();
        m.setCuenta(cuenta);
        m.setTipo(tipo);
        m.setValor(valor);
        m.setDescripcion(descripcion);
        m.setSaldoResultante(saldoResultante);
        return m;
    }

    // ------------------------------------------------------------------ Utilidades

    /**
     * Bloquea la fila con SELECT ... FOR UPDATE y recarga su estado.
     *
     * El código del taller usa em.find(..., PESSIMISTIC_WRITE), pero si la cuenta ya
     * estaba cargada en el EntityManager (p. ej. la cuenta receptora del comercio),
     * Hibernate bloquea la fila sin volver a leer el saldo, y dos pagos simultáneos
     * podrían pisarse. refresh(..., PESSIMISTIC_WRITE) siempre relee el saldo bloqueado.
     */
    private Cuenta bloquear(EntityManager em, Long idCuenta) {
        Cuenta cuenta = em.find(Cuenta.class, idCuenta);
        if (cuenta != null) {
            em.refresh(cuenta, LockModeType.PESSIMISTIC_WRITE);
        }
        return cuenta;
    }

    private boolean esViolacionDeUnicidad(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof org.hibernate.exception.ConstraintViolationException) {
                return true;
            }
        }
        return false;
    }

    private void validarImporte(BigDecimal importe) {
        if (importe == null
                || importe.compareTo(BigDecimal.ZERO) <= 0
                || importe.compareTo(IMPORTE_MAXIMO) > 0
                || importe.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Importe inválido");
        }
    }
}

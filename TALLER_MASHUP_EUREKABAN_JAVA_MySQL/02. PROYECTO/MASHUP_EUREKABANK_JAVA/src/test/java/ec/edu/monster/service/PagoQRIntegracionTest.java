package ec.edu.monster.service;

import ec.edu.monster.config.JpaUtil;
import ec.edu.monster.config.Configuracion;
import ec.edu.monster.integration.URLPagoQR;
import ec.edu.monster.model.CodigoQR;
import ec.edu.monster.model.Cuenta;
import ec.edu.monster.model.Pago;
import ec.edu.monster.repository.PagoRepository;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import jakarta.persistence.EntityManager;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Matriz de pruebas QR01-QR16 del taller, a nivel de servicio, contra MySQL.
 *
 * Requiere una BD con 01, 02, 04 y 05 cargados. MODIFICA DATOS (crea pagos),
 * así que NO se ejecuta contra la BD compartida por defecto:
 *
 *   mvnw test -DpruebasBD=true   (con EUREKA_DB_URL / USER / PASSWORD definidas)
 */
class PagoQRIntegracionTest {

    static final String QR_ACTIVO = "3f1c9a2e-5b7d-4e8a-9c6f-1a2b3c4d5e6f";
    static final String QR_INACTIVO = "00000000-0000-4000-8000-000000000001";
    static final String QR_EXPIRADO = "00000000-0000-4000-8000-000000000002";
    static final String QR_INEXISTENTE = "11111111-2222-4333-8444-555555555555";

    static final String CUENTA_JUAN = "22000012345";
    static final String CUENTA_JUAN_2 = "22000012346";
    static final String CUENTA_MARIA = "22000067890";
    static final String CUENTA_COMERCIO = "99000012345";

    final PagoService pagos = new PagoService();
    final QRService qrs = new QRService();
    final PagoRepository repo = new PagoRepository();

    static Long juan;
    static Long maria;

    @BeforeAll
    static void verificarEntorno() {
        org.junit.jupiter.api.Assumptions.assumeTrue(
            Boolean.getBoolean("pruebasBD"),
            "Pruebas de BD desactivadas (use -DpruebasBD=true)");
        juan = cuenta(CUENTA_JUAN).getCliente().getIdCliente();
        maria = cuenta(CUENTA_MARIA).getCliente().getIdCliente();
    }

    // ------------------------------------------------------------------ QR01-QR04

    @Test
    void qr01_qrValidoIdentificaComercio() {
        CodigoQR qr = qrs.buscarVigente(QR_ACTIVO).orElseThrow();
        assertEquals("Supermercado Los Andes", qr.getEstablecimiento().getNombre());
    }

    @Test
    void qr02_qrInexistenteSeRechaza() {
        assertTrue(qrs.buscarVigente(QR_INEXISTENTE).isEmpty());
        assertTrue(qrs.buscarVigente("no-es-un-uuid").isEmpty());
        var e = assertThrows(IllegalArgumentException.class,
            () -> pagar(CUENTA_JUAN, QR_INEXISTENTE, "1.00"));
        assertEquals("Código QR no encontrado", e.getMessage());
    }

    @Test
    void qr03_qrInactivoSeRechaza() {
        assertTrue(qrs.buscarVigente(QR_INACTIVO).isEmpty());
        var e = assertThrows(IllegalArgumentException.class,
            () -> pagar(CUENTA_JUAN, QR_INACTIVO, "1.00"));
        assertEquals("Código QR inactivo", e.getMessage());
    }

    @Test
    void qr04_qrExpiradoSeRechaza() {
        assertTrue(qrs.buscarVigente(QR_EXPIRADO).isEmpty());
        var e = assertThrows(IllegalArgumentException.class,
            () -> pagar(CUENTA_JUAN, QR_EXPIRADO, "1.00"));
        assertEquals("Código QR expirado", e.getMessage());
    }

    // ------------------------------------------------------------------ QR05-QR06

    @Test
    void qr06_importesInvalidosSeRechazan() {
        for (String importe : new String[]{"-5.00", "0", "0.00", "1.005"}) {
            assertThrows(IllegalArgumentException.class,
                () -> pagar(CUENTA_JUAN, QR_ACTIVO, importe), "importe " + importe);
        }
    }

    // ------------------------------------------------------------------ QR07-QR08

    @Test
    void qr08_cuentaAjenaSeRechaza() {
        Cuenta cuentaMaria = cuenta(CUENTA_MARIA);
        BigDecimal saldoMaria = cuentaMaria.getSaldo();
        Long idCuentaMaria = cuentaMaria.getIdCuenta();
        BigDecimal importe = new BigDecimal("1.00");
        String clave = clave();
        assertThrows(SecurityException.class,
            () -> pagos.procesarPago(juan, idCuentaMaria, QR_ACTIVO, importe, clave));
        assertEquals(saldoMaria, cuenta(CUENTA_MARIA).getSaldo());
    }

    // ------------------------------------------------------------------ QR09-QR10

    @Test
    void qr09_pagoValidoDebitaAcreditaYRegistra() {
        BigDecimal origenAntes = cuenta(CUENTA_JUAN).getSaldo();
        BigDecimal comercioAntes = cuenta(CUENTA_COMERCIO).getSaldo();
        long movimientosAntes = contarMovimientos();

        String referencia = pagar(CUENTA_JUAN, QR_ACTIVO, "45.50");

        assertEquals(origenAntes.subtract(new BigDecimal("45.50")), cuenta(CUENTA_JUAN).getSaldo());
        assertEquals(comercioAntes.add(new BigDecimal("45.50")), cuenta(CUENTA_COMERCIO).getSaldo());
        assertEquals(movimientosAntes + 2, contarMovimientos(), "un débito y un crédito");

        Pago pago = repo.buscarComprobante(referencia, juan).orElseThrow();
        assertEquals("CONFIRMADO", pago.getEstado());
        assertEquals(0, new BigDecimal("45.50").compareTo(pago.getImporte()));
        assertEquals(CUENTA_JUAN, pago.getCuentaOrigen().getNumeroCuenta());
    }

    @Test
    void qr10_saldoInsuficienteSeRechaza() {
        BigDecimal saldo = cuenta(CUENTA_JUAN).getSaldo();
        String masQueElSaldo = saldo.add(BigDecimal.ONE).toPlainString();
        var e = assertThrows(IllegalArgumentException.class,
            () -> pagar(CUENTA_JUAN, QR_ACTIVO, masQueElSaldo));
        assertEquals("Saldo insuficiente", e.getMessage());
        assertEquals(saldo, cuenta(CUENTA_JUAN).getSaldo());
    }

    // ------------------------------------------------------------------ QR11-QR12

    @Test
    void qr11_comercioInactivoSeRechaza() {
        ejecutarSql("UPDATE establecimientos SET estado = 'INACTIVO' WHERE ruc = '1799999999001'");
        try {
            assertTrue(qrs.buscarVigente(QR_ACTIVO).isEmpty());
            var e = assertThrows(IllegalArgumentException.class,
                () -> pagar(CUENTA_JUAN, QR_ACTIVO, "1.00"));
            assertEquals("Establecimiento inactivo", e.getMessage());
        } finally {
            ejecutarSql("UPDATE establecimientos SET estado = 'ACTIVO' WHERE ruc = '1799999999001'");
        }
    }

    @Test
    void qr12_monedasDiferentesSeRechazan() {
        ejecutarSql("UPDATE cuentas SET moneda = 'EUR' WHERE numero_cuenta = '" + CUENTA_JUAN_2 + "'");
        try {
            var e = assertThrows(IllegalArgumentException.class,
                () -> pagar(CUENTA_JUAN_2, QR_ACTIVO, "1.00"));
            assertEquals("Las monedas no coinciden", e.getMessage());
        } finally {
            ejecutarSql("UPDATE cuentas SET moneda = 'USD' WHERE numero_cuenta = '" + CUENTA_JUAN_2 + "'");
        }
    }

    // ------------------------------------------------------------------ QR13-QR14

    @Test
    void qr13_repetirSolicitudNoDuplicaElPago() {
        String clave = clave();
        Long idCuenta = cuenta(CUENTA_JUAN).getIdCuenta();
        pagos.procesarPago(juan, idCuenta, QR_ACTIVO, new BigDecimal("2.00"), clave);
        BigDecimal saldoTrasPrimero = cuenta(CUENTA_JUAN).getSaldo();

        BigDecimal mismoImporte = new BigDecimal("2.00");
        assertThrows(IllegalStateException.class,
            () -> pagos.procesarPago(juan, idCuenta, QR_ACTIVO, mismoImporte, clave));
        assertEquals(saldoTrasPrimero, cuenta(CUENTA_JUAN).getSaldo());
    }

    @Test
    void qr14_errorAlGuardarRevierteDebitoYCredito() {
        BigDecimal origenAntes = cuenta(CUENTA_JUAN).getSaldo();
        BigDecimal comercioAntes = cuenta(CUENTA_COMERCIO).getSaldo();
        long movimientosAntes = contarMovimientos();

        // Clave de 80 caracteres: no cabe en VARCHAR(64), MySQL falla al hacer
        // commit DESPUÉS de haber calculado débito y crédito.
        String claveDemasiadoLarga = "x".repeat(80);
        Long idCuentaJuan = cuenta(CUENTA_JUAN).getIdCuenta();
        BigDecimal importe = new BigDecimal("3.00");
        assertThrows(RuntimeException.class,
            () -> pagos.procesarPago(juan, idCuentaJuan, QR_ACTIVO, importe, claveDemasiadoLarga));

        assertEquals(origenAntes, cuenta(CUENTA_JUAN).getSaldo(), "débito revertido");
        assertEquals(comercioAntes, cuenta(CUENTA_COMERCIO).getSaldo(), "crédito revertido");
        assertEquals(movimientosAntes, contarMovimientos());
    }

    // ------------------------------------------------------------------ QR15-QR16

    @Test
    void qr15_historialMuestraLosPagos() {
        String referencia = pagar(CUENTA_JUAN, QR_ACTIVO, "1.25");
        List<Pago> historial = repo.listarPorCliente(juan);
        assertTrue(historial.stream().anyMatch(p -> p.getReferencia().equals(referencia)));
        assertTrue(repo.listarPorCliente(maria).stream().noneMatch(p -> p.getReferencia().equals(referencia)));
    }

    @Test
    void qr16_comprobanteAjenoNoSeEntrega() {
        String referencia = pagar(CUENTA_JUAN, QR_ACTIVO, "1.10");
        assertTrue(repo.buscarComprobante(referencia, juan).isPresent());
        assertTrue(repo.buscarComprobante(referencia, maria).isEmpty());
    }

    // ------------------------------------------------------------------ Extra

    @Test
    void pagosSimultaneosNoPierdenSaldo() throws Exception {
        BigDecimal comercioAntes = cuenta(CUENTA_COMERCIO).getSaldo();
        BigDecimal juanAntes = cuenta(CUENTA_JUAN).getSaldo();
        BigDecimal mariaAntes = cuenta(CUENTA_MARIA).getSaldo();
        Long idJuan = cuenta(CUENTA_JUAN).getIdCuenta();
        Long idMaria = cuenta(CUENTA_MARIA).getIdCuenta();

        ExecutorService pool = Executors.newFixedThreadPool(8);
        List<Future<String>> resultados = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            boolean deJuan = i % 2 == 0;
            resultados.add(pool.submit(() -> pagos.procesarPago(
                deJuan ? juan : maria, deJuan ? idJuan : idMaria,
                QR_ACTIVO, new BigDecimal("1.00"), clave())));
        }
        for (Future<String> f : resultados) {
            assertNotNull(f.get());
        }
        pool.shutdown();

        assertEquals(comercioAntes.add(new BigDecimal("20.00")), cuenta(CUENTA_COMERCIO).getSaldo());
        assertEquals(juanAntes.subtract(new BigDecimal("10.00")), cuenta(CUENTA_JUAN).getSaldo());
        assertEquals(mariaAntes.subtract(new BigDecimal("10.00")), cuenta(CUENTA_MARIA).getSaldo());
    }

    @Test
    void generarQrYLeerloDevuelveElToken() throws Exception {
        Long idEstablecimiento = qrs.buscarVigente(QR_ACTIVO).orElseThrow()
            .getEstablecimiento().getIdEstablecimiento();

        Long idQR = qrs.generarCodigo(idEstablecimiento);
        byte[] png = qrs.generarImagen(idQR, "").orElseThrow();

        BufferedImage imagen = ImageIO.read(new ByteArrayInputStream(png));
        String contenido = new MultiFormatReader().decode(
            new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(imagen)))).getText();

        String token = QR_ACTIVO;
        assertEquals(URLPagoQR.generar(Configuracion.valor("EUREKA_PUBLIC_BASE_URL"), "", token), contenido);
        assertTrue(qrs.buscarVigente(token).isPresent(), "el token leído existe en la BD");
    }

    // ------------------------------------------------------------------ Helpers

    private String pagar(String numeroCuenta, String token, String importe) {
        Cuenta c = cuenta(numeroCuenta);
        return pagos.procesarPago(c.getCliente().getIdCliente(), c.getIdCuenta(),
            token, new BigDecimal(importe), clave());
    }

    private static String clave() {
        return UUID.randomUUID().toString();
    }

    private static Cuenta cuenta(String numero) {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.createQuery(
                    "SELECT c FROM Cuenta c JOIN FETCH c.cliente WHERE c.numeroCuenta = :n", Cuenta.class)
                .setParameter("n", numero).getSingleResult();
        } finally {
            em.close();
        }
    }

    private static long contarMovimientos() {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.createQuery("SELECT COUNT(m) FROM Movimiento m", Long.class).getSingleResult();
        } finally {
            em.close();
        }
    }

    private static void ejecutarSql(String sql) {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            em.createNativeQuery(sql).executeUpdate();
            em.getTransaction().commit();
        } finally {
            em.close();
        }
    }
}

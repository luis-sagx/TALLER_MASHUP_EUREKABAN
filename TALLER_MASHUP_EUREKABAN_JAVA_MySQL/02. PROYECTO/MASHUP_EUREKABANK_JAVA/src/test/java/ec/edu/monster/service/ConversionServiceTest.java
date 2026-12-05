package ec.edu.monster.service;

import ec.edu.monster.integration.TasaCambio;
import ec.edu.monster.integration.TipoCambioProvider;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class ConversionServiceTest {
    @Test void aplicaLaTasaRecibidaYRedondeaACentavos() {
        TipoCambioProvider provider = (from, to) -> new TasaCambio(from, to, new BigDecimal("0.9234"), LocalDate.of(2026, 11, 30));
        ResultadoConversion result = new ConversionService(provider).convertir(new BigDecimal("100.00"), "usd", "eur");
        assertEquals(new BigDecimal("92.34"), result.importeConvertido());
        assertEquals(new BigDecimal("0.9234"), result.tasa());
        assertEquals("USD", result.monedaOrigen());
        assertEquals("EUR", result.monedaDestino());
    }

    @Test void mismaMonedaEvitaLlamadaExterna() {
        AtomicInteger calls = new AtomicInteger();
        TipoCambioProvider provider = (from, to) -> { calls.incrementAndGet(); throw new AssertionError(); };
        ResultadoConversion result = new ConversionService(provider).convertir(new BigDecimal("12.50"), "USD", "USD");
        assertEquals(new BigDecimal("12.50"), result.importeConvertido());
        assertEquals(BigDecimal.ONE, result.tasa());
        assertEquals(0, calls.get());
    }

    @Test void rechazaImporteNoPositivoYCodigoMonedaInvalido() {
        ConversionService service = new ConversionService((from, to) -> fail("No debe consultar al proveedor"));
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> service.convertir(null, "USD", "EUR")),
                () -> assertThrows(IllegalArgumentException.class, () -> service.convertir(BigDecimal.ZERO, "USD", "EUR")),
                () -> assertThrows(IllegalArgumentException.class, () -> service.convertir(BigDecimal.ONE, "US", "EUR"))
        );
    }
}

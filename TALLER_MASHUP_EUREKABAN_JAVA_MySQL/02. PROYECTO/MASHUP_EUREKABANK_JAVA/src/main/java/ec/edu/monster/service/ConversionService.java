package ec.edu.monster.service;

import ec.edu.monster.config.Tiempo;
import ec.edu.monster.integration.TasaCambio;
import ec.edu.monster.integration.TipoCambioProvider;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Objects;

public class ConversionService {
    private final TipoCambioProvider proveedor;
    public ConversionService() { this(new ec.edu.monster.integration.FrankfurterClient()); }
    public ConversionService(TipoCambioProvider proveedor) { this.proveedor = Objects.requireNonNull(proveedor); }

    public ResultadoConversion convertir(BigDecimal importe, String origen, String destino) {
        if (importe == null || importe.signum() <= 0) throw new IllegalArgumentException("El importe debe ser mayor que cero.");
        origen = normalizar(origen); destino = normalizar(destino);
        if (origen.equals(destino)) return new ResultadoConversion(importe, origen,
                importe.setScale(2, RoundingMode.HALF_UP), destino, BigDecimal.ONE, Tiempo.hoy());
        TasaCambio tasa = proveedor.obtenerTasa(origen, destino);
        if (tasa == null || tasa.tasa() == null || tasa.tasa().signum() <= 0)
            throw new IllegalStateException("El servicio de tasas devolvió una respuesta inválida.");
        BigDecimal convertido = importe.multiply(tasa.tasa()).setScale(2, RoundingMode.HALF_UP);
        return new ResultadoConversion(importe, origen, convertido, destino, tasa.tasa(), tasa.fecha());
    }

    private String normalizar(String moneda) {
        if (moneda == null || !moneda.trim().matches("(?i)[a-z]{3}"))
            throw new IllegalArgumentException("Selecciona un código de moneda válido de tres letras.");
        return moneda.trim().toUpperCase(Locale.ROOT);
    }
}

package ec.edu.monster.service;
import java.math.BigDecimal;
import java.time.LocalDate;
public record ResultadoConversion(BigDecimal importeOriginal, String monedaOrigen,
                                  BigDecimal importeConvertido, String monedaDestino,
                                  BigDecimal tasa, LocalDate fechaTasa) {
    // Jakarta EL de Payara resuelve propiedades JSP mediante getters JavaBean.
    // Conservamos los accessors del record para los servicios y añadimos getters
    // convencionales para expresiones como ${resultado.importeOriginal}.
    public BigDecimal getImporteOriginal() { return importeOriginal; }
    public String getMonedaOrigen() { return monedaOrigen; }
    public BigDecimal getImporteConvertido() { return importeConvertido; }
    public String getMonedaDestino() { return monedaDestino; }
    public BigDecimal getTasa() { return tasa; }
    public LocalDate getFechaTasa() { return fechaTasa; }
}

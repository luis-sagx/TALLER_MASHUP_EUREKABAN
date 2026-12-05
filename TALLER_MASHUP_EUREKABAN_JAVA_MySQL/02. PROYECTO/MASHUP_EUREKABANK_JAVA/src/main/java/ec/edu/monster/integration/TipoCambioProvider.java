package ec.edu.monster.integration;
@FunctionalInterface
public interface TipoCambioProvider { TasaCambio obtenerTasa(String monedaOrigen, String monedaDestino); }

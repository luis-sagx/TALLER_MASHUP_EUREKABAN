package ec.edu.monster.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;

public class FrankfurterClient implements TipoCambioProvider {
    private static final String API_URL = "https://api.frankfurter.dev/v1/latest";
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private final ObjectMapper json = new ObjectMapper();

    @Override public TasaCambio obtenerTasa(String origen, String destino) {
        String url = API_URL + "?base=" + encode(origen) + "&symbols=" + encode(destino);
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(12))
                .header("Accept", "application/json").GET().build();
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) throw new IllegalStateException("Frankfurter respondió con HTTP " + response.statusCode() + ".");
            JsonNode root = json.readTree(response.body());
            JsonNode rate = root.path("rates").path(destino);
            if (!rate.isNumber()) throw new IllegalStateException("Frankfurter no devolvió una tasa para " + destino + ".");
            return new TasaCambio(origen, destino, new BigDecimal(rate.asText()), LocalDate.parse(root.path("date").asText()));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("La consulta de tasas fue interrumpida.", e);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo conectar con Frankfurter.", e);
        }
    }

    private String encode(String value) { return URLEncoder.encode(value, StandardCharsets.UTF_8); }
}

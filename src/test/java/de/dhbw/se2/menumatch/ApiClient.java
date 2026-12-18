package de.dhbw.se2.menumatch;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Minimal HTTP client that calls the REST interface S01 exactly like the Basis-App would:
 * plain HTTP + JSON, no additional client library (A01).
 */
public class ApiClient {

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .proxy(HttpClient.Builder.NO_PROXY)
            .build();
    private final JsonMapper json;
    private final String basisUrl;

    public ApiClient(int port, JsonMapper json) {
        this.basisUrl = "http://localhost:" + port;
        this.json = json;
    }

    public Antwort post(String pfad, String jsonBody) {
        HttpRequest anfrage = HttpRequest.newBuilder(URI.create(basisUrl + pfad))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();
        try {
            long start = System.nanoTime();
            HttpResponse<String> antwort = http.send(anfrage, HttpResponse.BodyHandlers.ofString());
            long dauerNanos = System.nanoTime() - start;
            return new Antwort(antwort.statusCode(), json.readTree(antwort.body()), antwort.body(), dauerNanos);
        } catch (IOException e) {
            throw new IllegalStateException("HTTP-Aufruf fehlgeschlagen: " + pfad, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    public String formatiert(JsonNode knoten) {
        return json.writerWithDefaultPrettyPrinter().writeValueAsString(knoten);
    }

    public record Antwort(int httpStatus, JsonNode body, String roh, long dauerNanos) {

        public String status() {
            return body.path("status").asString();
        }
    }
}

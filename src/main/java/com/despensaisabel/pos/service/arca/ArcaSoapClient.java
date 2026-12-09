package com.despensaisabel.pos.service.arca;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public class ArcaSoapClient {

    private final HttpClient httpClient;

    public ArcaSoapClient() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public String postSoap(String endpointUrl, String soapAction, String envelopeXml) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(endpointUrl))
                    .timeout(Duration.ofSeconds(14))
                    .header("Content-Type", "text/xml; charset=utf-8")
                    .POST(HttpRequest.BodyPublishers.ofString(envelopeXml, StandardCharsets.UTF_8));

            if (soapAction != null) {
                builder.header("SOAPAction", "\"" + soapAction + "\"");
            }

            HttpResponse<String> response = httpClient.send(
                    builder.build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            int status = response.statusCode();
            String body = response.body() != null ? response.body() : "";

            if (status >= 500 && !body.contains("Fault")) {
                throw new ArcaException("ARCA respondió con error temporal HTTP " + status + ".", true);
            }
            if (status >= 400 && body.isBlank()) {
                throw new ArcaException("Error HTTP " + status + " al comunicarse con ARCA.", status >= 500);
            }
            return body;
        } catch (ArcaException ex) {
            throw ex;
        } catch (HttpTimeoutException ex) {
            throw new ArcaException("Tiempo de espera agotado al conectar con ARCA (posible caída temporal o sin internet).", ex, true);
        } catch (IOException ex) {
            throw new ArcaException("Sin conexión con ARCA: " + ex.getMessage(), ex, true);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ArcaException("Consulta a ARCA interrumpida.", ex, true);
        }
    }
}

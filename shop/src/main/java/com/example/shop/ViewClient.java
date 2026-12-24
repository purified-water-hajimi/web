package com.example.shop;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.http.HttpHeaders;
import tools.jackson.databind.ObjectMapper;

@Component
public class ViewClient {

    private final ObjectMapper json;
    private final URI platform;
    private final String auth;
    private final HttpClient client = HttpClient.newBuilder()
            .cookieHandler(new CookieManager()).connectTimeout(Duration.ofSeconds(2)).build();

    public ViewClient(ObjectMapper json, @Value("${shop.platform}") URI platform,
                      @Value("${shop.login}") String login, @Value("${shop.password}") String password) {
        this.json = json;
        this.platform = platform;
        auth = "Basic " + HttpHeaders.encodeBasicAuth(login, password, java.nio.charset.StandardCharsets.UTF_8);
    }

    record Event(UUID eventId, String visitor, long productId, String category, long viewedAt) {}
    record Session(String header, String token) {}
    record Reply(String result) {}

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(platform.resolve(path)).timeout(Duration.ofSeconds(3))
                .header("Authorization", auth);
    }

    public boolean send(String visitor, Product product) {
        var event = new Event(UUID.randomUUID(), visitor, product.id(), product.category(), System.currentTimeMillis());
        try {
            var handler = HttpResponse.BodyHandlers.ofString();
            var session = client.send(request("/api/session").GET().build(), handler);
            if (session.statusCode() != 200) return false;
            var csrf = json.readValue(session.body(), Session.class);
            var req = request("/api/advertiser/views").header(csrf.header(), csrf.token())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(event))).build();
            var response = client.send(req, handler);
            if (response.statusCode() != 200) return false;
            String result = json.readValue(response.body(), Reply.class).result();
            return "updated".equals(result) || "duplicate".equals(result) || "stale".equals(result);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return false;
        } catch (java.io.IOException | RuntimeException ex) {
            return false;
        }
    }
}

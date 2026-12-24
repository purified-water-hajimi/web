package com.example.news;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class AdClient {
    public record Ad(boolean filled, String deliveryId, String name, String imgUrl) {}
    record Token(String header, String token) {}

    private final ObjectMapper json;
    private final URI base;
    private final String auth;
    private final HttpClient client = HttpClient.newBuilder().cookieHandler(new CookieManager())
            .connectTimeout(Duration.ofSeconds(2)).build();

    public AdClient(ObjectMapper json, @Value("${news.platform}") URI base,
                    @Value("${news.login}") String login, @Value("${news.password}") String pwd) {
        this.json = json;
        this.base = base;
        auth = "Basic " + HttpHeaders.encodeBasicAuth(login, pwd, StandardCharsets.UTF_8);
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(base.resolve(path)).timeout(Duration.ofSeconds(3))
                .header("Authorization", auth);
    }

    public Ad fetch(String visitor) {
        var empty = new Ad(false, null, null, null);
        try {
            var handler = HttpResponse.BodyHandlers.ofString();
            var session = client.send(request("/api/session").GET().build(), handler);
            if (session.statusCode() != 200) return empty;
            var csrf = json.readValue(session.body(), Token.class);
            var body = json.writeValueAsString(Map.of("visitor", visitor));
            var req = request("/api/publisher/slots/feed-card-01/deliver")
                    .header(csrf.header(), csrf.token()).header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build();
            var res = client.send(req, handler);
            if (res.statusCode() == 200) return json.readValue(res.body(), Ad.class);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (java.io.IOException | RuntimeException ex) {
            return empty;
        }
        return empty;
    }
}

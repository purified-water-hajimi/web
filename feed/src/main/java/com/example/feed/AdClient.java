package com.example.feed;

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

    public AdClient(ObjectMapper json, @Value("${feed.platform}") URI base,
                    @Value("${feed.login}") String login, @Value("${feed.password}") String pwd) {
        this.json = json;
        this.base = base;
        auth = "Basic " + HttpHeaders.encodeBasicAuth(login, pwd, StandardCharsets.UTF_8);
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(base.resolve(path)).timeout(Duration.ofSeconds(3))
                .header("Authorization", auth);
    }

    public Ad fetch(String visitor) {
        return send("/api/publisher/slots/feed-card-01/deliver", Map.of("visitor", visitor), Ad.class,
                new Ad(false, null, null, null));
    }

    record Reply(String result) {}

    public boolean report(String id, String type) {
        var event = Map.of("deliveryId", id, "eventId", id + "-" + type, "type", type);
        var reply = send("/api/publisher/slots/events", event, Reply.class, new Reply("failed"));
        return "charged".equals(reply.result()) || "duplicate".equals(reply.result());
    }

    private <T> T send(String path, Map<String, String> payload, Class<T> target, T empty) {
        try {
            var handler = HttpResponse.BodyHandlers.ofString();
            var session = client.send(request("/api/session").GET().build(), handler);
            if (session.statusCode() != 200) return empty;
            var csrf = json.readValue(session.body(), Token.class);
            var body = json.writeValueAsString(payload);
            var req = request(path)
                    .header(csrf.header(), csrf.token()).header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build();
            var res = client.send(req, handler);
            if (res.statusCode() == 200) return json.readValue(res.body(), target);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (java.io.IOException | RuntimeException ex) {
            return empty;
        }
        return empty;
    }
}

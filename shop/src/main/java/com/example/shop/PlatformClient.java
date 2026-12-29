package com.example.shop;

import java.math.BigDecimal;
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
public class PlatformClient {

    private final ObjectMapper json;
    private final URI platform;
    private final String auth;
    private final HttpClient client = HttpClient.newBuilder()
            .cookieHandler(new CookieManager()).connectTimeout(Duration.ofSeconds(2)).build();

    public PlatformClient(ObjectMapper json, @Value("${shop.platform}") URI platform,
                      @Value("${shop.login}") String login, @Value("${shop.password}") String password) {
        this.json = json;
        this.platform = platform;
        auth = "Basic " + HttpHeaders.encodeBasicAuth(login, password, java.nio.charset.StandardCharsets.UTF_8);
    }

    record Event(UUID eventId, String visitor, long productId, String category, long viewedAt, String name) {}
    record Session(String header, String token) {}
    record Reply(String result) {}

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(platform.resolve(path)).timeout(Duration.ofSeconds(3))
                .header("Authorization", auth);
    }

    private HttpResponse<String> post(String path, Object data) throws java.io.IOException, InterruptedException {
        var handler = HttpResponse.BodyHandlers.ofString();
        var session = client.send(request("/api/session").GET().build(), handler);
        if (session.statusCode() != 200) return session;
        var csrf = json.readValue(session.body(), Session.class);
        var req = request(path).header(csrf.header(), csrf.token())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(data))).build();
        return client.send(req, handler);
    }

    public record Draft(UUID requestId, long productId, String name, String category,
                        String creativeUrl, String budgetAmount) {}
    public record Receipt(long adId, String status, String message) {}
    public record Review(long adId, String name, String status, String reason, BigDecimal budget, String imgUrl) {}
    public record Edit(long productId, String creativeUrl, String budgetAmount) {}
    record Saved(long savedId) {}

    public boolean resubmit(long id, Edit edit) {
        String msg = "无法确认重新提交结果，请先刷新审核记录。";
        try {
            var res = post("/api/advertiser/ads/" + id + "/resubmit", edit);
            if (res.statusCode() == 409) return false;
            if (res.statusCode() == 400) throw new IllegalArgumentException("请检查素材和预算");
            if (res.statusCode() == 200) {
                var saved = json.readValue(res.body(), Saved.class);
                if (saved != null && saved.savedId() == id) return true;
            }
            throw new IllegalStateException(msg);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(msg, ex);
        } catch (java.io.IOException | tools.jackson.core.JacksonException ex) {
            throw new IllegalStateException(msg, ex);
        }
    }

    public Review[] reviews(long id) {
        String msg = "暂时无法查询审核记录，请稍后刷新。";
        try {
            var req = request("/api/advertiser/ads/reviews?productId=" + id).GET().build();
            var res = client.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) throw new IllegalStateException(msg);
            var rows = json.readValue(res.body(), Review[].class);
            if (rows == null) throw new IllegalStateException(msg);
            for (var row : rows) {
                if (row == null || row.adId() <= 0 || row.name() == null || row.status() == null
                        || row.budget() == null) throw new IllegalStateException(msg);
            }
            return rows;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(msg, ex);
        } catch (java.io.IOException | tools.jackson.core.JacksonException ex) {
            throw new IllegalStateException(msg, ex);
        }
    }

    public Receipt submit(Draft draft) {
        try {
            var res = post("/api/advertiser/ads", draft);
            if (res.statusCode() == 400) throw new IllegalArgumentException("平台拒收，请检查素材、预算和商品信息");
            if (res.statusCode() == 401 || res.statusCode() == 403) {
                throw new IllegalStateException("平台认证失败，请检查商家账号和平台密码");
            }
            if (res.statusCode() == 201) {
                var receipt = json.readValue(res.body(), Receipt.class);
                if (receipt != null && receipt.adId() > 0 && receipt.status() != null) return receipt;
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (java.io.IOException | tools.jackson.core.JacksonException ex) {
            throw new IllegalStateException("未确认平台结果，请保留当前表单重试", ex);
        }
        throw new IllegalStateException("未确认平台结果，请保留当前表单重试");
    }

    public boolean send(String visitor, Product product) {
        var event = new Event(UUID.randomUUID(), visitor, product.id(), product.category(),
                System.currentTimeMillis(), product.name());
        try {
            var response = post("/api/advertiser/views", event);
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

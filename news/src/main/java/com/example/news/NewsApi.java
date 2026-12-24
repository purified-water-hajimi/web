package com.example.news;

import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class NewsApi {
    private final NewsService news;

    public NewsApi(NewsService news) {
        this.news = news;
    }

    @GetMapping("/api/stories")
    List<StoryMapper.Story> list() {
        return news.list();
    }

    @PostMapping("/api/ad")
    AdClient.Ad ad(@RequestParam String visitor, HttpSession session) {
        if (!visitor.matches("[a-zA-Z0-9_-]{1,64}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        var ad = news.ad(visitor);
        if (ad.filled()) {
            synchronized (session) {
                var ids = new ArrayList<>(recent(session));
                ids.add(ad.deliveryId());
                if (ids.size() > 32) ids.removeFirst();
                session.setAttribute("recent", List.copyOf(ids));
            }
        }
        return ad;
    }

    private List<String> recent(HttpSession session) {
        return session.getAttribute("recent") instanceof List<?> list
                ? list.stream().map(Object::toString).toList() : List.of();
    }

    record Event(String deliveryId, String type) {}

    @PostMapping("/api/events")
    Map<String, Boolean> report(@RequestBody Event event, HttpSession session) {
        if (event.deliveryId() == null || !("view".equals(event.type()) || "click".equals(event.type()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        if (!recent(session).contains(event.deliveryId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return Map.of("accepted", news.report(event.deliveryId(), event.type()));
    }
}

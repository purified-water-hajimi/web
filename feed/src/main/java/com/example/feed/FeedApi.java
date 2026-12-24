package com.example.feed;

import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class FeedApi {
    private final FeedService feed;

    public FeedApi(FeedService feed) {
        this.feed = feed;
    }

    @GetMapping("/api/posts")
    List<PostMapper.Post> list(@RequestParam String visitor) {
        return feed.list(visitor);
    }

    @PostMapping("/api/posts")
    @ResponseStatus(HttpStatus.CREATED)
    void publish(@RequestParam String visitor, @RequestParam String body,
                 @RequestParam(defaultValue = "") String art) {
        feed.publish(visitor, body, art);
    }

    @PostMapping("/api/posts/{id}/like")
    void like(@PathVariable long id, @RequestParam String visitor, @RequestParam boolean liked) {
        feed.like(id, visitor, liked);
    }

    @GetMapping("/api/posts/{id}/replies")
    List<PostMapper.Reply> replies(@PathVariable long id) {
        return feed.replies(id);
    }

    @PostMapping("/api/posts/{id}/replies")
    @ResponseStatus(HttpStatus.CREATED)
    void reply(@PathVariable long id, @RequestParam String visitor, @RequestParam String body) {
        feed.reply(id, visitor, body);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    void invalid() {}

    @ExceptionHandler(java.util.NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    void missing() {
    }

    @PostMapping("/api/ad")
    AdClient.Ad ad(@RequestParam String visitor, HttpSession session) {
        var ad = feed.ad(visitor);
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
        return Map.of("accepted", feed.report(event.deliveryId(), event.type()));
    }
}

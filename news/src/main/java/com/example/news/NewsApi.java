package com.example.news;

import java.util.List;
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
    AdClient.Ad ad(@RequestParam String visitor) {
        if (!visitor.matches("[a-zA-Z0-9_-]{1,64}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return news.ad(visitor);
    }
}

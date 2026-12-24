package com.example.news;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class NewsService {
    private final StoryMapper stories;
    private final AdClient ads;

    public NewsService(StoryMapper stories, AdClient ads) {
        this.stories = stories;
        this.ads = ads;
    }

    public List<StoryMapper.Story> list() {
        return stories.list();
    }

    public AdClient.Ad ad(String visitor) {
        return ads.fetch(visitor);
    }

    public boolean report(String id, String type) {
        return ads.report(id, type);
    }
}

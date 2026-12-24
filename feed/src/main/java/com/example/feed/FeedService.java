package com.example.feed;

import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;

@Service
public class FeedService {
    private final PostMapper posts;
    private final AdClient ads;

    public FeedService(PostMapper posts, AdClient ads) {
        this.posts = posts;
        this.ads = ads;
    }

    private String check(String who) {
        if (!who.matches("demo-[a-d]")) throw new IllegalArgumentException();
        return who;
    }

    private String text(String body, int max) {
        if (body.isBlank() || body.strip().length() > max) throw new IllegalArgumentException();
        return body.strip();
    }

    private void require(long id) {
        if (!posts.exists(id)) throw new NoSuchElementException();
    }

    public List<PostMapper.Post> list(String who) {
        return posts.list(check(who));
    }

    public void publish(String who, String body, String art) {
        if (!List.of("", "bay", "court", "sun").contains(art)) throw new IllegalArgumentException();
        posts.publish(check(who), text(body, 280), art);
    }

    public void like(long id, String who, boolean liked) {
        require(id);
        if (liked) posts.like(id, check(who));
        else posts.unlike(id, check(who));
    }

    public void reply(long id, String who, String body) {
        require(id);
        posts.reply(id, check(who), text(body, 160));
    }

    public List<PostMapper.Reply> replies(long id) {
        require(id);
        return posts.replies(id);
    }

    public AdClient.Ad ad(String visitor) {
        return ads.fetch(check(visitor));
    }

    public boolean report(String id, String type) {
        return ads.report(id, type);
    }
}

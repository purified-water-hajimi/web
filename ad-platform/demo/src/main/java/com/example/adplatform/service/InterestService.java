package com.example.adplatform.service;

import java.util.List;
import java.util.UUID;

import com.example.adplatform.entity.Interest;
import com.example.adplatform.repository.InterestRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InterestService {

    private static final List<String> CHOICES = List.of(
            "运动鞋", "篮球", "衣服", "裤子", "燕麦", "方便面", "坚果", "收纳箱", "咖啡机");

    private final InterestRepo interests;

    public InterestService(InterestRepo interests) {
        this.interests = interests;
    }

    public record Profile(String visitor, String category, List<String> choices) {}

    @Transactional(readOnly = true)
    public Profile find(String visitor) {
        check(visitor);
        String category = interests.findById(visitor).map(Interest::getCategory).orElse(null);
        return new Profile(visitor, category, CHOICES);
    }

    @Transactional
    public Profile save(String visitor, String category) {
        validate(visitor, category);
        interests.initClock(visitor);
        interests.advance(visitor, System.currentTimeMillis());
        interests.put(visitor, category);
        return new Profile(visitor, category, CHOICES);
    }

    public record View(UUID eventId, String visitor, long productId, String category, long viewedAt) {}

    @Transactional
    public String report(long member, View view) {
        validate(view.visitor(), view.category());
        if (view.eventId() == null || view.productId() <= 0 || view.viewedAt() <= 0
                || view.viewedAt() > System.currentTimeMillis() + 5000) {
            throw new IllegalArgumentException("浏览事件编号、商品或时间无效");
        }
        int rows = interests.recordView(member, view.eventId().toString(), view.visitor(),
                view.productId(), view.category(), view.viewedAt());
        if (rows == 0) return "duplicate";
        interests.initClock(view.visitor());
        if (interests.advance(view.visitor(), view.viewedAt()) == 0) return "stale";
        interests.put(view.visitor(), view.category());
        return "updated";
    }

    private static void validate(String visitor, String category) {
        check(visitor);
        if (category == null || !CHOICES.contains(category)) {
            throw new IllegalArgumentException("请选择有效的兴趣类目");
        }
    }

    private static void check(String visitor) {
        if (visitor == null || !visitor.matches("[A-Za-z0-9_-]{1,64}")) {
            throw new IllegalArgumentException("用户标识限 1 到 64 位字母、数字、下划线或短横线");
        }
    }
}

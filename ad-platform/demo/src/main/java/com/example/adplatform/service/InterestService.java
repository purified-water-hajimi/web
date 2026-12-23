package com.example.adplatform.service;

import java.util.List;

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
        check(visitor);
        if (category == null || !CHOICES.contains(category)) {
            throw new IllegalArgumentException("请选择有效的兴趣类目");
        }
        interests.put(visitor, category);
        return new Profile(visitor, category, CHOICES);
    }

    private static void check(String visitor) {
        if (visitor == null || !visitor.matches("[A-Za-z0-9_-]{1,64}")) {
            throw new IllegalArgumentException("用户标识限 1 到 64 位字母、数字、下划线或短横线");
        }
    }
}

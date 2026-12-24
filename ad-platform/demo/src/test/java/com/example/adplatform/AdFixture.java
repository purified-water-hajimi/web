package com.example.adplatform;

import java.math.BigDecimal;
import java.util.UUID;

import com.example.adplatform.entity.Ad;
import com.example.adplatform.repository.AdRepository;

public final class AdFixture {

    private AdFixture() {
    }

    public static Ad pending(AdRepository ads, long merchantId) {
        String name = "review-" + UUID.randomUUID();
        Ad ad = new Ad(merchantId, name, "https://example.org/shoe.jpg", BigDecimal.TEN, "运动鞋");
        return ads.saveAndFlush(ad);
    }
}

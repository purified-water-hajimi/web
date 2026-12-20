package com.example.adplatform;

import java.math.BigDecimal;
import java.util.UUID;

import com.example.adplatform.persistence.Ad;
import com.example.adplatform.persistence.AdRepository;

public final class AdFixture {

    private AdFixture() {
    }

    public static Ad pending(AdRepository ads, long merchantId) {
        String name = "review-" + UUID.randomUUID();
        Ad ad = new Ad(merchantId, name, "https://example.org/shoe.jpg", BigDecimal.TEN);
        return ads.saveAndFlush(ad);
    }
}

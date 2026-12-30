package com.example.adplatform.service;

import java.math.BigDecimal;

import com.example.adplatform.AdFixture;
import com.example.adplatform.entity.Ad;
import com.example.adplatform.repository.AdRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class MerchantAdTest {

    private static final String IMG = "https://example.org/new.jpg";
    private static final BigDecimal BUDGET = new BigDecimal("35.50");

    @Autowired
    private AdvertiserAdService adSvc;

    @Autowired
    private AdRepository ads;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void checksProduct() {
        var key = java.util.UUID.randomUUID();
        var ad = adSvc.submitProduct(1L, key, 77, "上新", IMG, BUDGET, "篮球");
        long id = ad.adId();
        assertEquals(1, ads.rejectPendingAd(id, 0, "换图"));
        assertEquals(IMG, adSvc.reviews(1L, 77).getFirst().imgUrl());
        long count = ads.count();
        assertFalse(adSvc.resubmitAd(1L, id, 78L, IMG, BigDecimal.ONE));
        assertFalse(adSvc.resubmitAd(2L, id, 77L, IMG, BigDecimal.ONE));
        assertEquals("换图", read(id).reason());
        assertTrue(adSvc.resubmitAd(1L, id, 77L, IMG, BUDGET));
        assertFalse(adSvc.resubmitAd(1L, id, 77L, IMG, BigDecimal.ONE));
        assertEquals(count, ads.count());
        assertEquals(new Snapshot("上新", "PENDING", null, IMG, BUDGET), read(id));
    }

    @Test
    void scopesReviews() {
        var key = java.util.UUID.randomUUID();
        long id = 87654321L;
        var first = adSvc.submitProduct(1L, key, id, "上新", IMG, BUDGET, "篮球");
        adSvc.submitProduct(2L, key, id, "上新", IMG, BUDGET, "篮球");
        adSvc.submitProduct(1L, java.util.UUID.randomUUID(), id + 1, "上新", IMG, BUDGET, "篮球");
        var last = adSvc.submitProduct(1L, java.util.UUID.randomUUID(), id, "促销", IMG, BUDGET, "篮球");
        var rows = adSvc.reviews(1L, id);
        assertEquals(2, rows.size());
        assertEquals(last.adId(), rows.getFirst().adId());
        assertEquals(first.adId(), rows.getLast().adId());
        assertEquals("PENDING", rows.getFirst().status().name());
    }

    @Test
    void readsApproval() {
        var key = java.util.UUID.randomUUID();
        var ad = adSvc.submitProduct(1L, key, 87654322L, "上新", IMG, BUDGET, "篮球");
        assertEquals(1, ads.approvePendingAd(ad.adId(), 0));
        var row = adSvc.reviews(1L, 87654322L).getFirst();
        assertEquals("APPROVED", row.status().name());
        assertEquals(BUDGET, row.budget());
        org.junit.jupiter.api.Assertions.assertNull(row.reason());
    }

    @Test
    void separatesRequests() {
        var key = java.util.UUID.randomUUID();
        var a = adSvc.submitProduct(1L, key, 1, "上新", IMG, BUDGET, "篮球");
        var b = adSvc.submitProduct(2L, key, 1, "上新", IMG, BUDGET, "篮球");
        assertTrue(a.adId() != b.adId());
        assertThrows(IllegalArgumentException.class,
                () -> adSvc.submitProduct(1L, key, 1, "上新", IMG, BigDecimal.ONE, "篮球"));
    }

    @Test
    void retriesSubmission() {
        var key = java.util.UUID.randomUUID();
        long before = ads.count();
        var first = adSvc.submitProduct(1L, key, 32L, "球鞋", IMG, BUDGET, "运动鞋");
        var retry = adSvc.submitProduct(1L, key, 32L, "球鞋", IMG, BUDGET, "运动鞋");
        assertEquals(first.adId(), retry.adId());
        assertEquals("PENDING", first.status().name());
        assertEquals(before + 1, ads.count());
        assertEquals(32L, jdbc.queryForObject("SELECT product_id FROM ad_sources WHERE ad_id=?",
                Long.class, first.adId()));
        assertThrows(IllegalArgumentException.class,
                () -> adSvc.submitProduct(1L, key, 33L, "球鞋", IMG, BUDGET, "运动鞋"));
    }

    @Test
    void savesCategory() {
        adSvc.submitAd(1L, "限时特惠", IMG, BUDGET, "运动鞋");
        assertTrue(adSvc.findMyAds(1L, null).stream()
                .anyMatch(row -> row.name().equals("限时特惠") && row.category().equals("运动鞋")));
    }

    @Test
    void defaultCategory() {
        adSvc.submitAd(1L, "旧版提交", IMG, BUDGET, null);
        assertTrue(adSvc.findMyAds(1L, null).stream()
                .anyMatch(row -> row.name().equals("旧版提交") && row.category().equals("通用")));
    }

    @Test
    void badCategory() {
        long count = ads.count();
        assertThrows(IllegalArgumentException.class,
                () -> adSvc.submitAd(1L, "新品", IMG, BUDGET, "任意类目"));
        assertEquals(count, ads.count());
    }

    @Test
    void resubmitsOnce() {
        Ad ad = rejected(1L);
        long id = ad.getId();
        long count = ads.count();

        assertTrue(adSvc.resubmitAd(1L, id, " " + IMG + " ", BUDGET));
        Snapshot saved = read(id);
        assertEquals(new Snapshot(ad.getName(), "PENDING", null, IMG, BUDGET), saved);

        assertFalse(adSvc.resubmitAd(1L, id, "https://example.org/second.jpg", BigDecimal.ONE));
        assertEquals(saved, read(id));
        assertEquals(count, ads.count());
    }

    @Test
    void protectsOtherMerchant() {
        long id = rejected(2L).getId();
        Snapshot before = read(id);

        assertFalse(adSvc.resubmitAd(1L, id, IMG, BUDGET));
        assertEquals(before, read(id));
    }

    @Test
    void keepsOtherStates() {
        long id = AdFixture.pending(ads, 1L).getId();
        Snapshot pending = read(id);
        assertFalse(adSvc.resubmitAd(1L, id, IMG, BUDGET));
        assertEquals(pending, read(id));

        assertEquals(1, ads.approvePendingAd(id, 0));
        Snapshot approved = read(id);
        assertFalse(adSvc.resubmitAd(1L, id, IMG, BUDGET));
        assertEquals(approved, read(id));
    }

    @Test
    void rejectsBadInput() {
        long id = rejected(1L).getId();
        Snapshot before = read(id);

        assertThrows(IllegalArgumentException.class, () -> adSvc.resubmitAd(1L, id, "bad", BUDGET));
        assertThrows(IllegalArgumentException.class, () -> adSvc.resubmitAd(1L, id, IMG, BigDecimal.ZERO));
        assertEquals(before, read(id));
    }

    private Ad rejected(long merchantId) {
        Ad ad = AdFixture.pending(ads, merchantId);
        assertEquals(1, ads.rejectPendingAd(ad.getId(), 0, "图片不完整"));
        return ad;
    }

    private Snapshot read(long id) {
        return jdbc.queryForObject("""
                SELECT name, status, rejection_reason, creative_url, budget_amount
                FROM ads WHERE id = ?
                """, (rs, row) -> new Snapshot(rs.getString("name"), rs.getString("status"),
                rs.getString("rejection_reason"), rs.getString("creative_url"),
                rs.getBigDecimal("budget_amount")), id);
    }

    private record Snapshot(String name, String status, String reason, String imgUrl, BigDecimal budget) {}
}

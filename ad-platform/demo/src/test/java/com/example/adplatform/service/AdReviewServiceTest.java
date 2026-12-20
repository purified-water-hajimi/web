package com.example.adplatform.service;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class AdReviewServiceTest {

        @Autowired
        private AdReviewService reviewSvc;

        @Autowired
        private JdbcTemplate jdbc;

        @Test
        void approvesPendingAdOnlyOnce() {
                long adId = insertPendingAd();

                assertTrue(reviewSvc.approve(adId));

                String status = jdbc.queryForObject(
                                "SELECT status FROM ads WHERE id = ?", String.class, adId);
                assertEquals("APPROVED", status);

                assertFalse(reviewSvc.approve(adId));
        }

        @Test
        void rejectsPendingAdAndKeepsFirstReason() {
                long adId = insertPendingAd();

                assertTrue(reviewSvc.reject(adId, "  图片未显示完整商品  "));
                assertFalse(reviewSvc.reject(adId, "另一条原因"));

                assertEquals("REJECTED", jdbc.queryForObject(
                                "SELECT status FROM ads WHERE id = ?", String.class, adId));
                assertEquals("图片未显示完整商品", jdbc.queryForObject(
                                "SELECT rejection_reason FROM ads WHERE id = ?", String.class, adId));
        }

        @Test
        void approvedAdDisappearsFromPendingList() {
                long adId = insertPendingAd();
                String name = jdbc.queryForObject(
                                "SELECT name FROM ads WHERE id = ?", String.class, adId);

                assertTrue(reviewSvc.findPendingAds().stream()
                                .anyMatch(ad -> ad.getName().equals(name)));

                assertTrue(reviewSvc.approve(adId));

                assertFalse(reviewSvc.findPendingAds().stream()
                                .anyMatch(ad -> ad.getName().equals(name)));
        }

        private long insertPendingAd() {
                String adName = "review-test-" + UUID.randomUUID();
                jdbc.update(
                                "INSERT INTO ads (merchant_id, name, status) VALUES (?, ?, ?)",
                                1L, adName, "PENDING");

                return jdbc.queryForObject(
                                "SELECT id FROM ads WHERE name = ?", Long.class, adName);
        }
}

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
    private AdReviewService adReviewService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void approvesPendingAdOnlyOnce() {
        String adName = "approval-test-" + UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO ads (merchant_id, name, status) VALUES (?, ?, ?)",
                1L, adName, "PENDING");

        Long adId = jdbcTemplate.queryForObject(
                "SELECT id FROM ads WHERE name = ?", Long.class, adName);

        assertTrue(adReviewService.approve(adId));

        String status = jdbcTemplate.queryForObject(
                "SELECT status FROM ads WHERE id = ?", String.class, adId);
        assertEquals("APPROVED", status);

        assertFalse(adReviewService.approve(adId));
    }
}
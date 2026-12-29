package com.example.adplatform.service;

import java.math.BigDecimal;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import com.example.adplatform.AdFixture;
import com.example.adplatform.repository.AdRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class RaceTest {
    @Autowired AdReviewService review;
    @Autowired AdRepository ads;
    @Autowired JdbcTemplate db;

    @Test
    void oldPage() {
        long id = AdFixture.pending(ads, 1L).getId();
        try {
            assertTrue(review.reject(id, 0, "换图"));
            assertEquals(1, ads.resubmitRejectedAd(id, 1L, "https://example.org/new", BigDecimal.TEN));
            assertFalse(review.approve(id, 0));
            assertFalse(review.reject(id, 0, "旧图"));
            var ad = ads.findById(id).orElseThrow();
            assertEquals("PENDING", ad.getStatus().name());
            assertNull(ad.getRejectionReason());
            assertEquals(2, ad.getVersion());
            assertTrue(review.approve(id, 2));
        } finally {
            db.update("DELETE FROM ads WHERE id=?", id);
        }
    }

    @Test
    void twoApprovals() throws Exception {
        race(false);
    }

    @Test
    void mixedVotes() throws Exception {
        race(true);
    }

    private void race(boolean mixed) throws Exception {
        long id = AdFixture.pending(ads, 1L).getId();
        var gate = new CyclicBarrier(2);
        try (var pool = Executors.newFixedThreadPool(2)) {
            Callable<Boolean> yes = () -> {
                gate.await(5, TimeUnit.SECONDS);
                return review.approve(id, 0);
            };
            var a = pool.submit(yes);
            var b = pool.submit(() -> {
                gate.await(5, TimeUnit.SECONDS);
                return mixed ? review.reject(id, 0, "图不清晰") : review.approve(id, 0);
            });
            boolean first = a.get(15, TimeUnit.SECONDS);
            boolean second = b.get(15, TimeUnit.SECONDS);
            assertNotEquals(first, second);
            var ad = ads.findById(id).orElseThrow();
            boolean rejected = mixed && second;
            assertEquals(rejected ? "REJECTED" : "APPROVED", ad.getStatus().name());
            assertEquals(rejected ? "图不清晰" : null, ad.getRejectionReason());
            assertEquals(1, ad.getVersion());
        } finally {
            db.update("DELETE FROM ads WHERE id=?", id);
        }
    }
}

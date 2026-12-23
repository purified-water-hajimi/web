package com.example.adplatform.controller;

import java.util.List;
import java.util.Map;

import com.example.adplatform.dto.PendingAd;
import com.example.adplatform.service.AdReviewService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/ads")
public class ReviewApi {

    private final AdReviewService review;

    public ReviewApi(AdReviewService review) {
        this.review = review;
    }

    record Rejection(String reason) {}

    @GetMapping("/pending")
    List<PendingAd> pending() {
        return review.findPendingAds();
    }

    @PostMapping("/{id}/approve")
    Map<String, String> approve(@PathVariable long id) {
        return result(review.approve(id), "广告已批准");
    }

    @PostMapping("/{id}/reject")
    Map<String, String> reject(@PathVariable long id, @RequestBody Rejection form) {
        return result(review.reject(id, form.reason()), "广告已拒绝");
    }

    private Map<String, String> result(boolean ok, String msg) {
        if (!ok) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "广告不存在或已被审核");
        }
        return Map.of("message", msg);
    }
}

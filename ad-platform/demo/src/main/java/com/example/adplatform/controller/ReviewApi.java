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

    record Vote(Long version, String reason) {
        long checked() {
            if (version == null || version < 0) {
                throw new IllegalArgumentException("缺少有效审核版本，请刷新待审核列表");
            }
            return version;
        }
    }

    @GetMapping("/pending")
    List<PendingAd> pending() {
        return review.findPendingAds();
    }

    @PostMapping("/{id}/approve")
    Map<String, String> approve(@PathVariable long id, @RequestBody Vote form) {
        return result(review.approve(id, form.checked()), "广告已批准");
    }

    @PostMapping("/{id}/reject")
    Map<String, String> reject(@PathVariable long id, @RequestBody Vote form) {
        return result(review.reject(id, form.checked(), form.reason()), "广告已拒绝");
    }

    private Map<String, String> result(boolean ok, String msg) {
        if (!ok) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "广告已变化或已审核，请刷新待审核列表");
        }
        return Map.of("message", msg);
    }
}

package com.example.adplatform.controller;

import com.example.adplatform.service.AdReviewService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AdminAdController {

    private static final String PENDING_URL = "/admin/ads/pending";
    private static final String ALREADY_REVIEWED = "广告不存在或已被审核";

    private final AdReviewService reviewSvc;

    public AdminAdController(AdReviewService reviewSvc) {
        this.reviewSvc = reviewSvc;
    }

    @GetMapping(PENDING_URL)
    public String pendingAds(Model model) {
        model.addAttribute("ads", reviewSvc.findPendingAds());
        return "admin/pending-ads";
    }

    @PostMapping("/admin/ads/{id}/approve")
    public String approve(
            @PathVariable("id") long adId,
            RedirectAttributes attrs) {

        boolean ok = reviewSvc.approve(adId);

        attrs.addFlashAttribute("msg",
                ok ? "广告已批准" : ALREADY_REVIEWED);

        return "redirect:" + PENDING_URL;
    }

    @PostMapping("/admin/ads/{id}/reject")
    public String reject(
            @PathVariable("id") long adId,
            @RequestParam(value = "reason", defaultValue = "") String reason,
            RedirectAttributes attrs) {

        try {
            boolean ok = reviewSvc.reject(adId, reason);
            attrs.addFlashAttribute("msg",
                    ok ? "广告已拒绝" : ALREADY_REVIEWED);
        } catch (IllegalArgumentException ex) {
            attrs.addFlashAttribute("msg", ex.getMessage());
        }

        return "redirect:" + PENDING_URL;
    }
}

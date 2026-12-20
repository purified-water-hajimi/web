package com.example.adplatform.web;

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

    private final AdReviewService adReviewService;

    public AdminAdController(AdReviewService adReviewService) {
        this.adReviewService = adReviewService;
    }

    @GetMapping("/admin/ads/pending")
    public String pendingAds(Model model) {
        model.addAttribute("ads", adReviewService.findPendingAds());
        return "admin/pending-ads";
    }

    @PostMapping("/admin/ads/{id}/approve")
    public String approve(
            @PathVariable("id") long adId,
            RedirectAttributes attrs) {

        boolean ok = adReviewService.approve(adId);

        attrs.addFlashAttribute("msg",
                ok ? "广告已批准" : "广告不存在或已被审核");

        return "redirect:/admin/ads/pending";
    }

    @PostMapping("/admin/ads/{id}/reject")
    public String reject(
            @PathVariable("id") long adId,
            @RequestParam(value = "reason", defaultValue = "") String reason,
            RedirectAttributes attrs) {

        try {
            boolean ok = adReviewService.reject(adId, reason);
            attrs.addFlashAttribute("msg",
                    ok ? "广告已拒绝" : "广告不存在或已被审核");
        } catch (IllegalArgumentException ex) {
            attrs.addFlashAttribute("msg", ex.getMessage());
        }

        return "redirect:/admin/ads/pending";
    }
}

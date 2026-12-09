package com.example.adplatform.web;

import java.math.BigDecimal;

import com.example.adplatform.service.AdvertiserAdService;
import com.example.adplatform.service.AdvertiserAdService.AdStatus;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AdvertiserAdController {

    private final AdvertiserAdService adService;

    public AdvertiserAdController(AdvertiserAdService adService) {
        this.adService = adService;
    }

    @GetMapping("/advertiser/ads")
    public String listAds(
            @RequestParam(name = "status", required = false) AdStatus status,
            Model model) {
        return renderAds(model, status);
    }

    @PostMapping("/advertiser/ads")
    public String submitAd(
            @RequestParam("name") String name,
            @RequestParam(name = "creativeUrl", defaultValue = "") String creativeUrl,
            @RequestParam("budgetAmount") BigDecimal budgetAmount,
            Model model,
            HttpServletResponse response) {
        try {
            adService.submitAd(name, creativeUrl, budgetAmount);
        } catch (IllegalArgumentException ex) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            model.addAttribute("submissionError", ex.getMessage());
            model.addAttribute("submittedName", name);
            model.addAttribute("submittedCreativeUrl", creativeUrl);
            model.addAttribute("submittedBudget", budgetAmount.toString());
            return renderAds(model, null);
        }
        return "redirect:/advertiser/ads";
    }

    private String renderAds(Model model, AdStatus status) {
        model.addAttribute("ads", adService.findMyAds(status));
        model.addAttribute("adStatuses", AdStatus.values());
        model.addAttribute("selectedStatus", status);
        return "advertiser/ads";
    }
}

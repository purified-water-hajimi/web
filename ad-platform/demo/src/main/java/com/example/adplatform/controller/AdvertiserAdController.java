package com.example.adplatform.controller;

import java.math.BigDecimal;

import com.example.adplatform.domain.AdStatus;
import com.example.adplatform.service.AdvertiserAdService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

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
            @RequestParam(name = "name", defaultValue = "") String name,
            @RequestParam(name = "creativeUrl", defaultValue = "") String imgUrl,
            @RequestParam(name = "budgetAmount", defaultValue = "") String rawBudget,
            Model model,
            HttpServletResponse response) {
        try {
            adService.submitAd(name, imgUrl, parseBudget(rawBudget));
        } catch (IllegalArgumentException ex) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            model.addAttribute("submissionError", ex.getMessage());
            model.addAttribute("submittedName", name);
            model.addAttribute("submittedCreativeUrl", imgUrl);
            model.addAttribute("submittedBudget", rawBudget);
            return renderAds(model, null);
        }
        return "redirect:/advertiser/ads";
    }

    @PostMapping("/advertiser/ads/{id}/resubmit")
    public String resubmitAd(
            @PathVariable("id") long adId,
            @RequestParam(name = "creativeUrl", defaultValue = "") String imgUrl,
            @RequestParam(name = "budgetAmount", defaultValue = "") String rawBudget,
            Model model,
            HttpServletResponse response) {
        if (!adService.ownsAd(adId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        try {
            if (!adService.resubmitAd(adId, imgUrl, parseBudget(rawBudget))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT);
            }
        } catch (IllegalArgumentException ex) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            model.addAttribute("resubmitError", ex.getMessage());
            model.addAttribute("editId", adId);
            model.addAttribute("editUrl", imgUrl);
            model.addAttribute("editBudget", rawBudget);
            return renderAds(model, AdStatus.REJECTED);
        }
        return "redirect:/advertiser/ads?status=PENDING";
    }

    private static BigDecimal parseBudget(String value) {
        if (value.isBlank()) {
            throw new IllegalArgumentException("请填写预算");
        }
        try {
            return new BigDecimal(value.strip());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("预算格式不正确，请填写数字", ex);
        }
    }

    private String renderAds(Model model, AdStatus status) {
        model.addAttribute("ads", adService.findMyAds(status));
        model.addAttribute("adStatuses", AdStatus.values());
        model.addAttribute("selectedStatus", status);
        return "advertiser/ads";
    }
}

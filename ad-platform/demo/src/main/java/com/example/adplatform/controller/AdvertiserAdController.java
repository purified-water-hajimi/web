package com.example.adplatform.controller;

import java.math.BigDecimal;
import java.security.Principal;

import com.example.adplatform.config.MerchantAccounts;
import com.example.adplatform.domain.AdStatus;
import com.example.adplatform.dto.AdEdit;
import com.example.adplatform.service.AdvertiserAdService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AdvertiserAdController {

    private final AdvertiserAdService adService;
    private final MerchantAccounts accounts;

    public AdvertiserAdController(AdvertiserAdService adService, MerchantAccounts accounts) {
        this.adService = adService;
        this.accounts = accounts;
    }

    @ModelAttribute("merchantName")
    public String merchantName(Principal user) {
        return user == null || !accounts.enabled() ? "演示模式" : user.getName();
    }

    @GetMapping("/advertiser/ads")
    public String listAds(
            Principal user,
            @RequestParam(name = "status", required = false) AdStatus status,
            Model model) {
        return renderAds(model, accounts.idOf(user), status);
    }

    @PostMapping("/advertiser/ads")
    public String submitAd(
            Principal user,
            @RequestParam(name = "name", defaultValue = "") String name,
            @RequestParam(name = "creativeUrl", defaultValue = "") String imgUrl,
            @RequestParam(name = "budgetAmount", defaultValue = "") String rawBudget,
            Model model,
            HttpServletResponse response) {
        long merchantId = accounts.idOf(user);
        try {
            adService.submitAd(merchantId, name, imgUrl, parseBudget(rawBudget));
        } catch (IllegalArgumentException ex) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            model.addAttribute("submissionError", ex.getMessage());
            model.addAttribute("submittedName", name);
            model.addAttribute("submittedCreativeUrl", imgUrl);
            model.addAttribute("submittedBudget", rawBudget);
            return renderAds(model, merchantId, null);
        }
        return "redirect:/advertiser/ads";
    }

    @GetMapping("/advertiser/ads/{id}/edit")
    public String editAd(Principal user, @PathVariable("id") long adId,
            Model model, HttpServletResponse response) {
        return renderEdit(model, response, accounts.idOf(user), adId);
    }

    private String renderEdit(Model model, HttpServletResponse response, long merchantId, long adId) {
        AdEdit ad = adService.findRejected(merchantId, adId).orElse(null);
        if (ad == null) {
            if (!adService.ownsAd(merchantId, adId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            }
            return showConflict(model, response, merchantId);
        }
        model.addAttribute("editId", adId);
        model.addAttribute("editAd", ad);
        if (!model.containsAttribute("resubmitError")) {
            model.addAttribute("editUrl", ad.imgUrl());
            model.addAttribute("editBudget", ad.budget());
        }
        return "advertiser/ads";
    }

    @PostMapping("/advertiser/ads/{id}/resubmit")
    public String resubmitAd(
            Principal user,
            @PathVariable("id") long adId,
            @RequestParam(name = "creativeUrl", defaultValue = "") String imgUrl,
            @RequestParam(name = "budgetAmount", defaultValue = "") String rawBudget,
            Model model,
            RedirectAttributes attrs,
            HttpServletResponse response) {
        long merchantId = accounts.idOf(user);
        if (!adService.ownsAd(merchantId, adId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        try {
            if (!adService.resubmitAd(merchantId, adId, imgUrl, parseBudget(rawBudget))) {
                return showConflict(model, response, merchantId);
            }
        } catch (IllegalArgumentException ex) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            model.addAttribute("resubmitError", ex.getMessage());
            model.addAttribute("editUrl", imgUrl);
            model.addAttribute("editBudget", rawBudget);
            return renderEdit(model, response, merchantId, adId);
        }
        attrs.addFlashAttribute("savedId", adId);
        return "redirect:/advertiser/ads?status=PENDING";
    }

    private String showConflict(Model model, HttpServletResponse response, long merchantId) {
        response.setStatus(HttpServletResponse.SC_CONFLICT);
        model.addAttribute("conflict", "这条广告的审核状态已变化，请在列表中查看最新状态。");
        return renderAds(model, merchantId, null);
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

    private String renderAds(Model model, long merchantId, AdStatus status) {
        model.addAttribute("editEnabled", accounts.enabled());
        model.addAttribute("ads", adService.findMyAds(merchantId, status));
        model.addAttribute("adStatuses", AdStatus.values());
        model.addAttribute("selectedStatus", status);
        return "advertiser/ads";
    }
}

package com.example.adplatform.web;

import com.example.adplatform.service.AdvertiserAdService.AdStatus;
import org.springframework.web.bind.annotation.RequestParam;
import com.example.adplatform.service.AdvertiserAdService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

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
        model.addAttribute("ads", adService.findMyAds(status));
        model.addAttribute("adStatuses", AdStatus.values());
        model.addAttribute("selectedStatus", status);
        return "advertiser/ads";
    }
}
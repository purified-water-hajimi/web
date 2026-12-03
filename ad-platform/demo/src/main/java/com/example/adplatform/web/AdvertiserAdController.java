package com.example.adplatform.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AdvertiserAdController {

    @GetMapping("/advertiser/ads")
    public String listAds(Model model) {
        model.addAttribute("adName", "运动鞋广告");
        model.addAttribute("reviewStatus", "待审核");
        return "advertiser/ads";
    }
}
package com.example.adplatform.controller;

import java.util.Map;

import com.example.adplatform.service.InterestService;
import com.example.adplatform.service.LoginUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ViewApi {

    private final InterestService interests;

    public ViewApi(InterestService interests) {
        this.interests = interests;
    }

    @PostMapping("/api/advertiser/views")
    Map<String, String> report(@AuthenticationPrincipal LoginUser user,
                               @RequestBody InterestService.View view) {
        return Map.of("result", interests.report(user.getMemberId(), view));
    }
}

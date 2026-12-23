package com.example.adplatform.controller;

import com.example.adplatform.service.InterestService;
import com.example.adplatform.service.InterestService.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/interests")
public class InterestApi {

    private final InterestService interests;

    public InterestApi(InterestService interests) {
        this.interests = interests;
    }

    record Change(String visitor, String category) {}

    @GetMapping
    Profile find(@RequestParam String visitor) {
        return interests.find(visitor);
    }

    @PostMapping
    Profile save(@RequestBody Change form) {
        return interests.save(form.visitor(), form.category());
    }
}

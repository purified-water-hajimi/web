package com.example.adplatform.controller;

import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PageApi {

    @GetMapping(value = {"/admin/members", "/admin/ads/pending", "/admin/interests", "/publisher/slots",
            "/advertiser/ads", "/advertiser/ads/{id:[0-9]+}/edit"}, produces = MediaType.TEXT_HTML_VALUE)
    ClassPathResource page() {
        return new ClassPathResource("static/index.html");
    }
}

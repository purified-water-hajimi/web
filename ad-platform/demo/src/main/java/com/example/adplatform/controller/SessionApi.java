package com.example.adplatform.controller;

import java.security.Principal;

import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SessionApi {

    record Session(String username, String header, String token) {}

    @GetMapping("/api/session")
    Session current(Principal user, CsrfToken csrf) {
        return new Session(user.getName(), csrf.getHeaderName(), csrf.getToken());
    }
}

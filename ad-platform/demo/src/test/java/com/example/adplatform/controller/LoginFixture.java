package com.example.adplatform.controller;

import java.util.UUID;

import com.example.adplatform.repository.UserFixture;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;

final class LoginFixture {

    private LoginFixture() {
    }

    static HttpHeaders account(JdbcTemplate jdbc, String role, Long memberId) {
        String login = "web-" + UUID.randomUUID();
        UserFixture.addUser(jdbc, login, role, memberId);
        return basic(login, UserFixture.PASSWORD);
    }

    static HttpHeaders basic(String login, String pwd) {
        var headers = new HttpHeaders();
        headers.setBasicAuth(login, pwd);
        return headers;
    }
}

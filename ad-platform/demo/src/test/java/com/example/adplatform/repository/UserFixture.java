package com.example.adplatform.repository;

import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;

final class UserFixture {

    static final String HASH = PasswordEncoderFactories.createDelegatingPasswordEncoder()
            .encode(UUID.randomUUID().toString());

    private UserFixture() {
    }

    static void addUser(JdbcTemplate jdbc, String name, String role, Long memberId) {
        jdbc.update("""
                INSERT INTO platform_users (username, password_hash, role_code, member_id)
                VALUES (?, ?, ?, ?)
                """, name, HASH, role, memberId);
    }
}

package com.example.adplatform.repository;

import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;

public final class UserFixture {

    public static final String PASSWORD = UUID.randomUUID().toString();
    static final String HASH = PasswordEncoderFactories.createDelegatingPasswordEncoder()
            .encode(PASSWORD);

    private UserFixture() {
    }

    public static void addUser(JdbcTemplate jdbc, String name, String role, Long memberId) {
        jdbc.update("""
                INSERT INTO platform_users (username, password_hash, role_code, member_id)
                VALUES (?, ?, ?, ?)
                """, name, HASH, role, memberId);
    }
}

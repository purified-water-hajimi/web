package com.example.adplatform.repository;

import java.util.UUID;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static com.example.adplatform.repository.UserFixture.addUser;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepo;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManager em;

    private final String login = "lookup-" + UUID.randomUUID();

    @Test
    void findsMatchingMerchant() {
        addUser(jdbc, login + "-a", "ADVERTISER", 1L);
        addUser(jdbc, login, "ADVERTISER", 2L);

        var user = userRepo.findByUsername(login).orElseThrow();
        em.clear();

        assertEquals(login, user.getUsername());
        assertEquals("广告投放商", user.getRole().getName());
        assertEquals(2L, user.getMember().getId());
        assertEquals("ADVERTISER", user.getMember().getType());
    }

    @Test
    void findsAdminWithoutMember() {
        addUser(jdbc, login, "ADMIN", null);

        var user = userRepo.findByUsername(login).orElseThrow();
        em.clear();

        assertEquals("系统管理员", user.getRole().getName());
        assertNull(user.getMember());
    }

    @Test
    void returnsDisabledAccount() {
        addUser(jdbc, login, "ADVERTISER", 1L);
        jdbc.update("UPDATE platform_users SET enabled = 0 WHERE username = ?", login);

        var user = userRepo.findByUsername(login).orElseThrow();

        assertFalse(user.isEnabled());
    }

    @Test
    void returnsEmptyWhenMissing() {
        addUser(jdbc, login + "-other", "ADMIN", null);

        assertTrue(userRepo.findByUsername(login).isEmpty());
    }
}

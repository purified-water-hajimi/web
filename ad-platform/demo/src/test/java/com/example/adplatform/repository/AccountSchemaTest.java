package com.example.adplatform.repository;

import java.sql.SQLException;
import java.util.UUID;

import com.example.adplatform.entity.PlatformUser;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class AccountSchemaTest {

    private static final int CHECK_FAILED = 3819;
    private static final int BAD_REFERENCE = 1452;
    private static final String HASH = PasswordEncoderFactories.createDelegatingPasswordEncoder()
            .encode(UUID.randomUUID().toString());

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManager em;

    private final String login = "user-" + UUID.randomUUID();

    @Test
    void readsAdminWithoutMember() {
        addUser(login, "ADMIN", null);
        var user = readUser();
        assertEquals(login, user.getUsername());
        assertEquals(HASH, user.getPasswordHash());
        assertEquals("ADMIN", user.getRole().getCode());
        assertEquals("系统管理员", user.getRole().getName());
        assertNull(user.getMember());
    }

    @Test
    void readsDisabledShopAccount() {
        long shopId = addMember("ADVERTISER");
        addUser(login, "ADVERTISER", shopId);
        jdbc.update("UPDATE platform_users SET enabled = 0 WHERE username = ?", login);
        var user = readUser();
        assertFalse(user.isEnabled());
        assertEquals("ADVERTISER", user.getRole().getCode());
        assertEquals(shopId, user.getMember().getId());
        assertEquals(login, user.getMember().getName());
        assertTrue(user.getMember().isEnabled());
    }

    @Test
    void readsDisabledMediaMember() {
        long mediaId = addMember("PUBLISHER");
        addUser(login, "PUBLISHER", mediaId);
        jdbc.update("UPDATE platform_members SET enabled = 0 WHERE id = ?", mediaId);
        var user = readUser();
        assertTrue(user.isEnabled());
        assertEquals("PUBLISHER", user.getRole().getCode());
        assertEquals("PUBLISHER", user.getMember().getType());
        assertFalse(user.getMember().isEnabled());
    }

    private PlatformUser readUser() {
        Long id = jdbc.queryForObject("SELECT id FROM platform_users WHERE username = ?", Long.class, login);
        return em.find(PlatformUser.class, id);
    }

    @Test
    void allowsAdminWithoutMember() {
        addUser(login, "ADMIN", null);
        assertEquals(1, jdbc.queryForObject("""
                SELECT COUNT(*) FROM platform_users
                WHERE username = ? AND enabled = 1 AND member_id IS NULL
                """, Integer.class, login));
    }

    @Test
    void allowsTwoUsersInOneShop() {
        long shopId = addMember("ADVERTISER");
        addUser(login, "ADVERTISER", shopId);
        addUser(login + "-b", "ADVERTISER", shopId);
        jdbc.update("UPDATE platform_users SET enabled = 0 WHERE username = ?", login);
        assertEquals(1, jdbc.queryForObject("""
                SELECT COUNT(*) FROM platform_users u
                JOIN platform_members m ON m.id = u.member_id
                WHERE m.id = ? AND u.enabled = 1 AND m.enabled = 1
                """, Integer.class, shopId));
    }

    @Test
    void enforcesUniqueLogin() {
        addUser(login, "ADMIN", null);
        assertThrows(DuplicateKeyException.class, () -> addUser(login, "ADVERTISER", 1L));
    }

    @Test
    void rejectsWrongMembership() {
        assertRejected("ADMIN", 1L, CHECK_FAILED);
        assertRejected("ADVERTISER", null, CHECK_FAILED);
        assertRejected("PUBLISHER", null, CHECK_FAILED);
    }

    @Test
    void separatesMediaFromShops() {
        long mediaId = addMember("PUBLISHER");
        assertRejected("ADVERTISER", mediaId, BAD_REFERENCE);
        assertRejected("PUBLISHER", 1L, BAD_REFERENCE);
        addUser(login, "PUBLISHER", mediaId);
    }

    @Test
    void rejectsUnknownReferences() {
        assertRejected("UNKNOWN", 1L, BAD_REFERENCE);
        assertRejected("ADVERTISER", -1L, BAD_REFERENCE);
    }

    private long addMember(String type) {
        jdbc.update("INSERT INTO platform_members (name, member_type) VALUES (?, ?)", login, type);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private void addUser(String name, String role, Long memberId) {
        jdbc.update("""
                INSERT INTO platform_users (username, password_hash, role_code, member_id)
                VALUES (?, ?, ?, ?)
                """, name, HASH, role, memberId);
    }

    private void assertRejected(String role, Long memberId, int code) {
        var error = assertThrows(DataAccessException.class, () -> addUser(login, role, memberId));
        var cause = assertInstanceOf(SQLException.class, error.getMostSpecificCause());
        assertEquals(code, cause.getErrorCode());
    }
}

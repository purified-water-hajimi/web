package com.example.adplatform.service;

import java.util.Set;
import java.util.UUID;

import com.example.adplatform.repository.UserFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.transaction.annotation.Transactional;

import static com.example.adplatform.repository.UserFixture.addUser;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class AccountServiceTest {

    @Autowired
    private AccountService accountSvc;

    @Autowired
    private JdbcTemplate jdbc;

    private final String login = "auth-" + UUID.randomUUID();
    private ProviderManager auth;

    @BeforeEach
    void setup() {
        auth = new ProviderManager(new DaoAuthenticationProvider(accountSvc::loadUserByUsername));
    }

    @Test
    void allowsAdminWithoutMember() {
        addUser(jdbc, login, "ADMIN", null);
        var user = authenticate(login, UserFixture.PASSWORD);
        assertEquals(Set.of("ROLE_ADMIN"), AuthorityUtils.authorityListToSet(user.getAuthorities()));
        assertNull(user.getMemberId());
    }

    @Test
    void keepsMerchantScopeAfterAuthentication() {
        addUser(jdbc, login, "ADVERTISER", 2L);
        var user = authenticate(login, UserFixture.PASSWORD);
        assertEquals(login, user.getUsername());
        assertEquals(Set.of("ROLE_ADVERTISER"), AuthorityUtils.authorityListToSet(user.getAuthorities()));
        assertEquals(2L, user.getMemberId());
        assertNull(user.getPassword());
    }

    @Test
    void allowsMediaAccount() {
        long mediaId = addMedia();
        addUser(jdbc, login, "PUBLISHER", mediaId);
        var user = authenticate(login, UserFixture.PASSWORD);
        assertEquals(Set.of("ROLE_PUBLISHER"), AuthorityUtils.authorityListToSet(user.getAuthorities()));
        assertEquals(mediaId, user.getMemberId());
    }

    @Test
    void disablesOnlyOneEmployee() {
        addUser(jdbc, login, "ADVERTISER", 1L);
        String colleague = login + "-b";
        addUser(jdbc, colleague, "ADVERTISER", 1L);
        jdbc.update("UPDATE platform_users SET enabled = 0 WHERE username = ?", login);

        assertThrows(DisabledException.class, () -> authenticate(login, UserFixture.PASSWORD));
        assertEquals(1L, authenticate(colleague, UserFixture.PASSWORD).getMemberId());
    }

    @Test
    void blocksUsersOfDisabledMember() {
        long mediaId = addMedia();
        addUser(jdbc, login, "PUBLISHER", mediaId);
        jdbc.update("UPDATE platform_members SET enabled = 0 WHERE id = ?", mediaId);
        assertThrows(DisabledException.class, () -> authenticate(login, UserFixture.PASSWORD));
    }

    @Test
    void blocksDisabledAdmin() {
        addUser(jdbc, login, "ADMIN", null);
        jdbc.update("UPDATE platform_users SET enabled = 0 WHERE username = ?", login);
        assertThrows(DisabledException.class, () -> authenticate(login, UserFixture.PASSWORD));
    }

    @Test
    void blocksOnlyTheDisabledShop() {
        String colleague = login + "-b";
        String other = login + "-c";
        addUser(jdbc, login, "ADVERTISER", 1L);
        addUser(jdbc, colleague, "ADVERTISER", 1L);
        addUser(jdbc, other, "ADVERTISER", 2L);
        jdbc.update("UPDATE platform_members SET enabled = 0 WHERE id = ?", 1L);

        assertThrows(DisabledException.class, () -> authenticate(login, UserFixture.PASSWORD));
        assertThrows(DisabledException.class, () -> authenticate(colleague, UserFixture.PASSWORD));
        assertEquals(2L, authenticate(other, UserFixture.PASSWORD).getMemberId());
    }

    @Test
    void separatesUsersWithSameRole() {
        String other = login + "-b";
        addUser(jdbc, login, "ADVERTISER", 1L);
        addUser(jdbc, other, "ADVERTISER", 2L);
        var first = authenticate(login, UserFixture.PASSWORD);
        var second = authenticate(other, UserFixture.PASSWORD);

        assertEquals(first.getAuthorities(), second.getAuthorities());
        assertEquals(1L, first.getMemberId());
        assertEquals(2L, second.getMemberId());
    }

    @Test
    void rejectsWrongPassword() {
        addUser(jdbc, login, "ADVERTISER", 1L);
        assertThrows(BadCredentialsException.class, () -> authenticate(login, "wrong"));
    }

    @Test
    void hidesMissingUsernameDuringAuthentication() {
        assertThrows(UsernameNotFoundException.class, () -> accountSvc.loadUserByUsername(login));
        assertThrows(BadCredentialsException.class, () -> authenticate(login, UserFixture.PASSWORD));
    }

    private LoginUser authenticate(String name, String pwd) {
        var request = UsernamePasswordAuthenticationToken.unauthenticated(name, pwd);
        var result = auth.authenticate(request);
        return assertInstanceOf(LoginUser.class, result.getPrincipal());
    }

    private long addMedia() {
        jdbc.update("INSERT INTO platform_members (name, member_type) VALUES (?, 'PUBLISHER')", login);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }
}

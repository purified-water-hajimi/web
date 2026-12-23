package com.example.adplatform.controller;

import java.util.UUID;

import com.example.adplatform.AdFixture;
import com.example.adplatform.repository.AdRepository;
import com.example.adplatform.repository.UserFixture;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static com.example.adplatform.controller.LoginFixture.account;
import static com.example.adplatform.controller.LoginFixture.basic;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Transactional
class DbLoginTest {

    private static final String LIST = "/api/advertiser/ads";
    private static final String REVIEW = "/api/admin/ads/pending";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private AdRepository ads;

    @Autowired
    private EntityManager em;

    @Autowired
    private PasswordEncoder encoder;

    private final String login = "db-" + UUID.randomUUID();

    @Test
    void scopesAds() throws Exception {
        UserFixture.addUser(jdbc, login, "ADVERTISER", 2L);
        var own = AdFixture.pending(ads, 2L);
        var other = AdFixture.pending(ads, 1L);
        mvc.perform(get("/api/session").headers(basic(login, UserFixture.PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(login)));
        mvc.perform(get(LIST).headers(basic(login, UserFixture.PASSWORD)).param("merchantId", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(own.getName())))
                .andExpect(content().string(not(containsString(other.getName()))));
    }

    @Test
    void allowsAdmin() throws Exception {
        mvc.perform(get(REVIEW).headers(account(jdbc, "ADMIN", null)))
                .andExpect(status().isOk());
    }

    @Test
    void requiresLogin() throws Exception {
        mvc.perform(get(LIST)).andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsBadPwd() throws Exception {
        UserFixture.addUser(jdbc, login, "ADVERTISER", 2L);
        mvc.perform(get(LIST).headers(basic(login, "wrong")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void blocksReview() throws Exception {
        mvc.perform(get(REVIEW).headers(account(jdbc, "ADVERTISER", 1L)))
                .andExpect(status().isForbidden());
    }

    @Test
    void checksUserStatus() throws Exception {
        UserFixture.addUser(jdbc, login, "ADVERTISER", 1L);
        var session = new MockHttpSession();
        var auth = basic(login, UserFixture.PASSWORD);
        mvc.perform(get(LIST).session(session).headers(auth)).andExpect(status().isOk());
        jdbc.update("UPDATE platform_users SET enabled = 0 WHERE username = ?", login);
        em.clear();
        mvc.perform(get(LIST).session(session).headers(auth)).andExpect(status().isUnauthorized());
    }

    @Test
    void checksNewPwd() throws Exception {
        UserFixture.addUser(jdbc, login, "ADMIN", null);
        var session = new MockHttpSession();
        var old = basic(login, UserFixture.PASSWORD);
        mvc.perform(get(REVIEW).session(session).headers(old)).andExpect(status().isOk());
        String next = UUID.randomUUID().toString();
        jdbc.update("UPDATE platform_users SET password_hash = ? WHERE username = ?", encoder.encode(next), login);
        em.clear();
        mvc.perform(get(REVIEW).session(session).headers(old)).andExpect(status().isUnauthorized());
        mvc.perform(get(REVIEW).session(session).headers(basic(login, next))).andExpect(status().isOk());
    }

    @Test
    void blocksDisabledShop() throws Exception {
        var first = account(jdbc, "ADVERTISER", 1L);
        var second = account(jdbc, "ADVERTISER", 2L);
        jdbc.update("UPDATE platform_members SET enabled = 0 WHERE id = 1");
        mvc.perform(get(LIST).headers(first)).andExpect(status().isUnauthorized());
        mvc.perform(get(LIST).headers(second)).andExpect(status().isOk());
    }

    @Test
    void blocksMedia() throws Exception {
        jdbc.update("INSERT INTO platform_members (name, member_type) VALUES (?, 'PUBLISHER')", login);
        Long id = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        var media = account(jdbc, "PUBLISHER", id);
        mvc.perform(get(REVIEW).headers(media)).andExpect(status().isForbidden());
        mvc.perform(get(LIST).headers(media)).andExpect(status().isForbidden());
    }

    @Test
    void rejectsUnknown() throws Exception {
        mvc.perform(get(REVIEW).headers(basic(login, UserFixture.PASSWORD)))
                .andExpect(status().isUnauthorized());
    }
}

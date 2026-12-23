package com.example.adplatform.controller;

import java.util.UUID;

import com.example.adplatform.repository.UserFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static com.example.adplatform.controller.LoginFixture.account;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Transactional
class MemberMvcTest {

    private static final String LIST = "/api/admin/members";
    private static final String ADS = "/api/advertiser/ads";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private final MockHttpSession session = new MockHttpSession();
    private final String name = "站点-" + UUID.randomUUID();
    private HttpHeaders admin;
    private HttpHeaders staff;
    private long shop;
    private long media;

    @BeforeEach
    void setup() {
        admin = account(jdbc, "ADMIN", null);
        shop = addMember("ADVERTISER");
        media = addMember("PUBLISHER");
        staff = account(jdbc, "ADVERTISER", shop);
    }

    @Test
    void listsBothTypes() throws Exception {
        mvc.perform(get(LIST).headers(admin))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(name + "ADVERTISER")))
                .andExpect(content().string(containsString(name + "PUBLISHER")))
                .andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[0].enabled").isBoolean());
    }

    @Test
    void controlsShopLogin() throws Exception {
        mvc.perform(get(ADS).headers(staff)).andExpect(status().isOk());
        mvc.perform(change(shop, "disable").headers(admin))
                .andExpect(status().isOk());
        assertFalse(enabled(shop));
        mvc.perform(get(ADS).headers(staff)).andExpect(status().isUnauthorized());
        mvc.perform(change(shop, "enable").headers(admin))
                .andExpect(status().isOk());
        mvc.perform(get(ADS).headers(staff)).andExpect(status().isOk());
    }

    @Test
    void controlsMedia() throws Exception {
        mvc.perform(change(media, "disable").headers(admin)).andExpect(status().isOk());
        assertFalse(enabled(media));
        assertTrue(enabled(shop));
        mvc.perform(change(media, "enable").headers(admin)).andExpect(status().isOk());
        assertTrue(enabled(media));
    }

    @Test
    void requiresAdmin() throws Exception {
        mvc.perform(get(LIST)).andExpect(status().isUnauthorized());
        mvc.perform(get(LIST).headers(staff)).andExpect(status().isForbidden());
        mvc.perform(change(media, "disable").headers(staff)).andExpect(status().isForbidden());
        assertTrue(enabled(media));
    }

    @Test
    void requiresCsrf() throws Exception {
        mvc.perform(post(LIST + "/" + shop + "/disable").headers(admin))
                .andExpect(status().isForbidden());
        assertTrue(enabled(shop));
    }

    @Test
    void filtersMedia() throws Exception {
        mvc.perform(get(LIST).headers(admin).param("type", "PUBLISHER"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(name + "PUBLISHER")))
                .andExpect(content().string(not(containsString(name + "ADVERTISER"))));
        mvc.perform(change(media, "disable").headers(admin).param("type", "PUBLISHER"))
                .andExpect(jsonPath("$.enabled").value(false));
        mvc.perform(get(LIST).headers(admin).param("type", "PUBLISHER"))
                .andExpect(content().string(not(containsString(name + "ADVERTISER"))));
    }

    @Test
    void ignoresRetry() throws Exception {
        mvc.perform(change(shop, "disable").headers(admin))
                .andExpect(jsonPath("$.changed").value(true));
        mvc.perform(change(shop, "disable").headers(admin))
                .andExpect(jsonPath("$.changed").value(false));
        assertFalse(enabled(shop));
    }

    @Test
    void keepsDisabledStaff() throws Exception {
        String login = "user-" + UUID.randomUUID();
        UserFixture.addUser(jdbc, login, "ADVERTISER", shop);
        jdbc.update("UPDATE platform_users SET enabled = 0 WHERE username = ?", login);
        mvc.perform(change(shop, "disable").headers(admin)).andExpect(status().isOk());
        mvc.perform(change(shop, "enable").headers(admin)).andExpect(status().isOk());
        mvc.perform(get(ADS).headers(LoginFixture.basic(login, UserFixture.PASSWORD)))
                .andExpect(status().isUnauthorized());
        mvc.perform(get(ADS).headers(staff)).andExpect(status().isOk());
    }

    @Test
    void rejectsMissingId() throws Exception {
        mvc.perform(change(-1, "disable").headers(admin)).andExpect(status().isNotFound());
        assertTrue(enabled(shop));
    }

    @Test
    void blocksGet() throws Exception {
        mvc.perform(get(LIST + "/" + shop + "/disable").headers(admin))
                .andExpect(status().isMethodNotAllowed());
        assertTrue(enabled(shop));
    }

    @Test
    void rejectsBadFilter() throws Exception {
        mvc.perform(change(shop, "disable").headers(admin).param("type", "ADMIN"))
                .andExpect(status().isBadRequest());
        assertTrue(enabled(shop));
    }

    @Test
    void deniesMedia() throws Exception {
        var editor = account(jdbc, "PUBLISHER", media);
        mvc.perform(get(LIST).headers(editor)).andExpect(status().isForbidden());
        mvc.perform(change(shop, "disable").headers(editor)).andExpect(status().isForbidden());
        assertTrue(enabled(shop));
    }

    @Test
    void checksPostLogin() throws Exception {
        mvc.perform(change(shop, "disable")).andExpect(status().isUnauthorized());
        assertTrue(enabled(shop));
    }

    @Test
    void opensPages() throws Exception {
        for (String path : new String[]{"/admin/ads/pending", "/admin/members"}) {
            mvc.perform(get(path).headers(admin))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("id=\"app\"")));
            mvc.perform(get(path).headers(staff)).andExpect(status().isForbidden());
        }
    }

    private long addMember(String type) {
        jdbc.update("INSERT INTO platform_members (name, member_type) VALUES (?, ?)", name + type, type);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private boolean enabled(long id) {
        return jdbc.queryForObject("SELECT enabled FROM platform_members WHERE id = ?", Boolean.class, id);
    }

    private MockHttpServletRequestBuilder change(long id, String action) throws Exception {
        var page = mvc.perform(get("/api/session").headers(admin).session(session))
                .andExpect(status().isOk()).andReturn();
        var csrf = (CsrfToken) page.getRequest().getAttribute(CsrfToken.class.getName());
        return post(LIST + "/" + id + "/" + action).session(session)
                .header(csrf.getHeaderName(), csrf.getToken());
    }
}

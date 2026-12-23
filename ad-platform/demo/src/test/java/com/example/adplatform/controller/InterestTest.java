package com.example.adplatform.controller;

import java.util.UUID;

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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Transactional
class InterestTest {

    private static final String API = "/api/admin/interests";
    private final String visitor = "test-" + UUID.randomUUID();
    private final MockHttpSession session = new MockHttpSession();
    private HttpHeaders admin;
    private CsrfToken csrf;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void setup() throws Exception {
        admin = account(jdbc, "ADMIN", null);
        var result = mvc.perform(get("/api/session").session(session).headers(admin))
                .andExpect(status().isOk()).andReturn();
        csrf = (CsrfToken) result.getRequest().getAttribute(CsrfToken.class.getName());
    }

    @Test
    void emptyProfile() throws Exception {
        mvc.perform(get(API).param("visitor", visitor).headers(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.visitor").value(visitor))
                .andExpect(jsonPath("$.category").isEmpty())
                .andExpect(jsonPath("$.choices").isArray());
        assertEquals(0, count());
    }

    @Test
    void correctsInterest() throws Exception {
        mvc.perform(save(visitor, "运动鞋").headers(admin)).andExpect(status().isOk());
        mvc.perform(save(visitor, "衣服").headers(admin)).andExpect(status().isOk());
        mvc.perform(get(API).param("visitor", visitor).headers(admin))
                .andExpect(jsonPath("$.category").value("衣服"));
        assertEquals(1, count());
    }

    @Test
    void separatesVisitors() throws Exception {
        mvc.perform(save(visitor, "运动鞋").headers(admin)).andExpect(status().isOk());
        mvc.perform(save(visitor + "b", "衣服").headers(admin)).andExpect(status().isOk());
        mvc.perform(get(API).param("visitor", visitor).headers(admin))
                .andExpect(jsonPath("$.category").value("运动鞋"));
    }

    @Test
    void blocksMerchant() throws Exception {
        var shop = account(jdbc, "ADVERTISER", 1L);
        mvc.perform(get(API).param("visitor", visitor).headers(shop)).andExpect(status().isForbidden());
        mvc.perform(save(visitor, "衣服").headers(shop)).andExpect(status().isForbidden());
    }

    @Test
    void checksToken() throws Exception {
        mvc.perform(post(API).headers(admin).contentType("application/json")
                        .content(body(visitor, "衣服")))
                .andExpect(status().isForbidden());
    }

    @Test
    void rejectsInvalid() throws Exception {
        mvc.perform(save(visitor, "篮球").headers(admin)).andExpect(status().isOk());
        mvc.perform(save(visitor, "无效").headers(admin)).andExpect(status().isBadRequest());
        mvc.perform(save(" ", "衣服").headers(admin)).andExpect(status().isBadRequest());
        mvc.perform(get(API).param("visitor", "a".repeat(65)).headers(admin))
                .andExpect(status().isBadRequest());
        mvc.perform(get(API).param("visitor", visitor).headers(admin))
                .andExpect(jsonPath("$.category").value("篮球"));
    }

    @Test
    void repeatsSave() throws Exception {
        for (int i = 0; i < 2; i++) {
            mvc.perform(save(visitor, "坚果").headers(admin)).andExpect(status().isOk());
        }
        assertEquals(1, count());
        mvc.perform(get(API).param("visitor", visitor.toUpperCase()).headers(admin))
                .andExpect(jsonPath("$.category").isEmpty());
    }

    @Test
    void requiresLogin() throws Exception {
        mvc.perform(get(API).param("visitor", visitor)).andExpect(status().isUnauthorized());
        mvc.perform(save(visitor, "衣服")).andExpect(status().isUnauthorized());
        assertEquals(0, count());
    }

    @Test
    void blocksMedia() throws Exception {
        jdbc.update("INSERT INTO platform_members (name, member_type) VALUES (?, 'PUBLISHER')", visitor);
        var media = account(jdbc, "PUBLISHER", jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class));
        mvc.perform(get("/admin/interests").headers(media)).andExpect(status().isForbidden());
        mvc.perform(get(API).param("visitor", visitor).headers(media)).andExpect(status().isForbidden());
        mvc.perform(save(visitor, "运动鞋").headers(media)).andExpect(status().isForbidden());
        assertEquals(0, count());
    }

    private int count() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM interests WHERE visitor = ?", Integer.class, visitor);
    }

    private String body(String id, String category) {
        return "{\"visitor\":\"" + id + "\",\"category\":\"" + category + "\"}";
    }

    private MockHttpServletRequestBuilder save(String id, String category) {
        return post(API).session(session).header(csrf.getHeaderName(), csrf.getToken())
                .contentType("application/json").content(body(id, category));
    }
}

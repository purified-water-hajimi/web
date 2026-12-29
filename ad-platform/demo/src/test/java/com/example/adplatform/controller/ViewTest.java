package com.example.adplatform.controller;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Transactional
class ViewTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    final String visitor = UUID.randomUUID().toString();
    final long time = System.currentTimeMillis() - 1000;

    ResultActions send(String id, String who, String category, long at) throws Exception {
        return send(id, who, category, at, "");
    }

    ResultActions send(String id, String who, String category, long at, String extra) throws Exception {
        var auth = LoginFixture.account(jdbc, "ADVERTISER", 1L);
        var session = new MockHttpSession();
        var req = mvc.perform(get("/api/session").session(session).headers(auth)).andReturn().getRequest();
        var csrf = (CsrfToken) req.getAttribute(CsrfToken.class.getName());
        return mvc.perform(post("/api/advertiser/views").headers(auth).session(session)
                .header(csrf.getHeaderName(), csrf.getToken()).contentType("application/json")
                .content("""
                        {"eventId":"%s","visitor":"%s","productId":1,"category":"%s","viewedAt":%d%s}
                        """.formatted(id, who, category, at, extra)));
    }

    String current(String who) {
        return jdbc.queryForObject("SELECT category FROM interests WHERE visitor=?", String.class, who);
    }

    @Test
    void updatesInterest() throws Exception {
        send(visitor, visitor, "运动鞋", time).andExpect(status().isOk());
        send(UUID.randomUUID().toString(), visitor, "衣服", time + 1).andExpect(status().isOk());
        assertEquals("衣服", current(visitor));
    }

    @Test
    void ignoresRetry() throws Exception {
        send(visitor, visitor, "运动鞋", time).andExpect(jsonPath("$.result").value("updated"));
        send(visitor, visitor, "运动鞋", time).andExpect(jsonPath("$.result").value("duplicate"));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM view_events WHERE visitor=?", Integer.class, visitor));
    }

    @Test
    void ignoresOlder() throws Exception {
        send(visitor, visitor, "衣服", time).andExpect(status().isOk());
        send(UUID.randomUUID().toString(), visitor, "篮球", time - 1)
                .andExpect(jsonPath("$.result").value("stale"));
        assertEquals("衣服", current(visitor));
    }

    @Test
    void isolatesVisitors() throws Exception {
        send(visitor, visitor, "衣服", time).andExpect(status().isOk());
        send(UUID.randomUUID().toString(), visitor + "b", "篮球", time).andExpect(status().isOk());
        assertEquals("衣服", current(visitor));
        assertEquals("篮球", current(visitor + "b"));
    }

    @Test
    void rejectsInvalid() throws Exception {
        send(visitor, visitor, "未知", time).andExpect(status().isBadRequest());
        send(visitor, visitor, "篮球", time + 60000).andExpect(status().isBadRequest());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM view_events WHERE visitor=?", Integer.class, visitor));
    }

    @Test
    void longName() throws Exception {
        send(visitor, visitor, "衣服", time, ",\"name\":\"" + "甲".repeat(81) + "\"")
                .andExpect(status().isBadRequest());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM view_events WHERE visitor=?", Integer.class, visitor));
    }

    @Test
    void requiresCsrf() throws Exception {
        mvc.perform(post("/api/advertiser/views").headers(LoginFixture.account(jdbc, "ADVERTISER", 1L)))
                .andExpect(status().isForbidden());
    }
}

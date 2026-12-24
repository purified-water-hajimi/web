package com.example.adplatform.controller;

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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Transactional
class DeliveryTest {
    static final String PATH = "/api/publisher/slots/feed-card-01/deliver";
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    HttpHeaders media;
    long owner;

    @BeforeEach
    void setup() {
        jdbc.update("INSERT INTO platform_members(name,member_type) VALUES ('测试站','PUBLISHER')");
        owner = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update("INSERT INTO slots(member_id,code,name) VALUES (?,'feed-card-01','首页')", owner);
        media = LoginFixture.account(jdbc, "PUBLISHER", owner);
        jdbc.update("INSERT INTO interests VALUES ('case-a','运动鞋'),('case-b','衣服')");
    }

    long ad(String category) {
        jdbc.update("""
                INSERT INTO ads(merchant_id,name,category,status,creative_url,budget_amount)
                VALUES (1,?,?,'APPROVED','https://example.org/image.png',10)
                """, category + "广告", category);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    ResultActions send(String visitor) throws Exception {
        var session = new MockHttpSession();
        var req = mvc.perform(get("/api/session").session(session).headers(media)).andReturn().getRequest();
        var token = (CsrfToken) req.getAttribute(CsrfToken.class.getName());
        return mvc.perform(post(PATH).headers(media).session(session)
                .header(token.getHeaderName(), token.getToken()).contentType("application/json")
                .content("{\"visitor\":\"" + visitor + "\"}"));
    }

    @Test
    void matchesVisitor() throws Exception {
        ad("通用");
        long shoe = ad("运动鞋");
        long shirt = ad("衣服");
        send("case-a").andExpect(status().isOk()).andExpect(jsonPath("$.adId").value(shoe))
                .andExpect(jsonPath("$.deliveryId").isNotEmpty());
        send("case-b").andExpect(jsonPath("$.adId").value(shirt));
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(DISTINCT id) FROM deliveries", Integer.class));
    }

    @Test
    void rejectsSlots() throws Exception {
        ad("运动鞋");
        send("invalid user").andExpect(status().isBadRequest());
        mvc.perform(post(PATH).headers(media)).andExpect(status().isForbidden());
        jdbc.update("UPDATE slots SET enabled=0 WHERE member_id=?", owner);
        send("case-a").andExpect(status().isNotFound());
        media = LoginFixture.account(jdbc, "ADVERTISER", 1L);
        send("case-a").andExpect(status().isForbidden());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM deliveries", Integer.class));
    }

    @Test
    void filtersAds() throws Exception {
        jdbc.update("UPDATE ads SET status='PENDING' WHERE id=?", ad("运动鞋"));
        jdbc.update("UPDATE ads SET status='REJECTED' WHERE id=?", ad("运动鞋"));
        jdbc.update("UPDATE ads SET creative_url=NULL WHERE id=?", ad("运动鞋"));
        long id = ad("运动鞋");
        jdbc.update("INSERT INTO ad_spend VALUES (?,10)", id);
        send("case-a").andExpect(jsonPath("$.filled").value(false));
        jdbc.update("UPDATE ad_spend SET spent=9.99 WHERE ad_id=?", id);
        send("case-a").andExpect(jsonPath("$.adId").value(id));
        jdbc.update("UPDATE platform_members SET enabled=0 WHERE id=1");
        send("case-a").andExpect(jsonPath("$.filled").value(false));
    }

    @Test
    void fallback() throws Exception {
        ad("衣服");
        send("case-a").andExpect(jsonPath("$.filled").value(false));
        long general = ad("通用");
        send("unknown").andExpect(jsonPath("$.adId").value(general));
        send("case-a").andExpect(jsonPath("$.adId").value(general));
    }
}

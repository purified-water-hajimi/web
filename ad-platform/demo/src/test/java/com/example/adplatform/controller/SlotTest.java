package com.example.adplatform.controller;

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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Transactional
class SlotTest {
    static final String PATH = "/api/publisher/slots";
    static final String BODY = """
            {"name":"首页推荐","code":"feed-card-01","memberId":1}
            """;
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    HttpHeaders media() {
        jdbc.update("INSERT INTO platform_members(name,member_type) VALUES ('媒体','PUBLISHER')");
        return LoginFixture.account(jdbc, "PUBLISHER", jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class));
    }

    ResultActions send(HttpHeaders auth, String path, String body) throws Exception {
        var session = new MockHttpSession();
        var req = mvc.perform(get("/api/session").session(session).headers(auth)).andReturn().getRequest();
        var token = (CsrfToken) req.getAttribute(CsrfToken.class.getName());
        return mvc.perform(post(PATH + path).headers(auth).session(session)
                .header(token.getHeaderName(), token.getToken()).contentType("application/json").content(body));
    }

    @Test
    void ownSlots() throws Exception {
        var a = media();
        var b = media();
        send(a, "", BODY).andExpect(status().isCreated());
        mvc.perform(get(PATH).headers(b)).andExpect(jsonPath("$.length()").value(0));
        send(b, "/feed-card-01/disable", "").andExpect(status().isNotFound());
        send(b, "", BODY).andExpect(status().isCreated());
        send(a, "/feed-card-01/disable", "").andExpect(status().isOk());
        mvc.perform(get(PATH).headers(a)).andExpect(jsonPath("$[0].enabled").value(false));
        mvc.perform(get(PATH).headers(b)).andExpect(jsonPath("$[0].enabled").value(true));
    }

    @Test
    void rejectsBad() throws Exception {
        var auth = media();
        send(auth, "", BODY.replace("feed-card-01", "a/b")).andExpect(status().isBadRequest());
        send(auth, "", BODY.replace("首页推荐", " ")).andExpect(status().isBadRequest());
        send(auth, "", BODY).andExpect(status().isCreated());
        send(auth, "", BODY).andExpect(status().isConflict());
    }

    @Test
    void guardsSlots() throws Exception {
        mvc.perform(get(PATH)).andExpect(status().isUnauthorized());
        mvc.perform(get(PATH).headers(LoginFixture.account(jdbc, "ADVERTISER", 1L)))
                .andExpect(status().isForbidden());
        mvc.perform(post(PATH).headers(media()).contentType("application/json").content(BODY))
                .andExpect(status().isForbidden());
    }
}

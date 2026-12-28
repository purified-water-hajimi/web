package com.example.adplatform.controller;

import com.example.adplatform.AdFixture;
import com.example.adplatform.repository.AdRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static com.example.adplatform.controller.LoginFixture.account;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Transactional
class ApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private AdRepository ads;

    @Test
    void guardsReviews() throws Exception {
        String path = "/api/advertiser/ads/reviews";
        mvc.perform(get(path).param("productId", "1")).andExpect(status().isUnauthorized());
        mvc.perform(get(path).param("productId", "1").headers(account(jdbc, "ADMIN", null)))
                .andExpect(status().isForbidden());
        var auth = account(jdbc, "ADVERTISER", 1L);
        mvc.perform(get(path).param("productId", "0").headers(auth)).andExpect(status().isBadRequest());
        mvc.perform(get(path).param("productId", "87654323").headers(auth))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void sendsToken() throws Exception {
        mvc.perform(get("/api/session").headers(account(jdbc, "ADMIN", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.header").isNotEmpty())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.username").isNotEmpty())
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void listsMembers() throws Exception {
        mvc.perform(get("/api/admin/members").headers(account(jdbc, "ADMIN", null)))
                .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                .andExpect(jsonPath("$[0].enabled").isBoolean())
                .andExpect(jsonPath("$[0].type").isString());
    }

    @Test
    void listsPending() throws Exception {
        var ad = AdFixture.pending(ads, 1L);
        mvc.perform(get("/api/admin/ads/pending").headers(account(jdbc, "ADMIN", null)))
                .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                .andExpect(content().string(containsString(ad.getName())));
    }

    @Test
    void scopesShop() throws Exception {
        var mine = AdFixture.pending(ads, 1L);
        var other = AdFixture.pending(ads, 2L);
        mvc.perform(get("/api/advertiser/ads?merchantId=2").headers(account(jdbc, "ADVERTISER", 1L)))
                .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                .andExpect(content().string(containsString(mine.getName())))
                .andExpect(content().string(not(containsString(other.getName()))));
    }

    @Test
    void guardsApi() throws Exception {
        mvc.perform(get("/api/admin/members")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/members").headers(account(jdbc, "ADVERTISER", 1L)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/members/1/disable").headers(account(jdbc, "ADMIN", null)))
                .andExpect(status().isForbidden());
    }

    @Test
    void guardsSession() throws Exception {
        mvc.perform(get("/api/session")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/session").headers(account(jdbc, "ADVERTISER", 1L)))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(jsonPath("$.member").doesNotExist());
    }

    @Test
    void guardsPages() throws Exception {
        var admin = account(jdbc, "ADMIN", null);
        var shop = account(jdbc, "ADVERTISER", 1L);
        for (String path : new String[]{"/advertiser/ads", "/advertiser/ads/3/edit"}) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
            mvc.perform(get(path).headers(admin)).andExpect(status().isForbidden());
            mvc.perform(get(path).headers(shop)).andExpect(status().isOk())
                    .andExpect(content().string(containsString("id=\"app\"")));
        }
    }

    @Test
    void rejectsFilters() throws Exception {
        mvc.perform(get("/api/admin/members?type=ADMIN").headers(account(jdbc, "ADMIN", null)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").isString());
        mvc.perform(get("/api/advertiser/ads?status=UNKNOWN").headers(account(jdbc, "ADVERTISER", 1L)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void guardsUnknown() throws Exception {
        mvc.perform(get("/api/unknown").headers(account(jdbc, "ADMIN", null)))
                .andExpect(status().isForbidden());
    }
}

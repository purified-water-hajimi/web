package com.example.adplatform.controller;

import java.math.BigDecimal;
import java.util.UUID;

import com.example.adplatform.AdFixture;
import com.example.adplatform.repository.AdRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.security.user.password=${random.uuid}")
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Transactional
class AdvertiserAdControllerTest {

    private static final String LIST = "/advertiser/ads";
    private static final String IMG = "https://example.org/shoe.jpg";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AdRepository ads;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManager em;

    private final String name = "submit-" + UUID.randomUUID();

    @Test
    void submitsPendingAd() throws Exception {
        mvc.perform(form(IMG, "12.50"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(LIST));
        BigDecimal budget = jdbc.queryForObject("""
                SELECT budget_amount FROM ads
                WHERE name = ? AND merchant_id = 1 AND status = 'PENDING' AND creative_url = ?
                """, BigDecimal.class, name, IMG);
        assertEquals(new BigDecimal("12.50"), budget);
        mvc.perform(get(LIST).param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(name)));
    }

    @Test
    void filtersMerchantAds() throws Exception {
        var own = AdFixture.pending(ads, 1L);
        var other = AdFixture.pending(ads, 2L);
        var pending = AdFixture.pending(ads, 1L);
        ads.rejectPendingAd(own.getId(), "原因一");
        ads.rejectPendingAd(other.getId(), "原因二");
        em.clear();

        mvc.perform(get(LIST).param("status", "REJECTED"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(own.getName())))
                .andExpect(content().string(not(containsString(other.getName()))))
                .andExpect(content().string(not(containsString(pending.getName()))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "0.001", "10000000000"})
    void blocksInvalidBudget(String budget) throws Exception {
        mvc.perform(form(IMG, budget))
                .andExpect(status().isBadRequest())
                .andExpect(model().attributeExists("submissionError"))
                .andExpect(model().attribute("submittedName", name));
        assertNotSaved();
    }

    @Test
    void requiresBudget() throws Exception {
        mvc.perform(post(LIST).param("name", name).param("creativeUrl", IMG))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("请填写预算")))
                .andExpect(model().attribute("submittedName", name));
        assertNotSaved();
    }

    @Test
    void reportsBadNumber() throws Exception {
        mvc.perform(form(IMG, "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("预算格式不正确")))
                .andExpect(model().attribute("submittedCreativeUrl", IMG));
        assertNotSaved();
    }

    @Test
    void requiresName() throws Exception {
        mvc.perform(post(LIST).param("creativeUrl", IMG).param("budgetAmount", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("广告名称应为")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ftp://example.org/img.jpg", "https://example.org:99999/img.jpg"})
    void blocksInvalidUrl(String url) throws Exception {
        mvc.perform(form(url, "5"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("HTTP 或 HTTPS")))
                .andExpect(model().attribute("submittedBudget", "5"));
        assertNotSaved();
    }

    private MockHttpServletRequestBuilder form(String url, String budget) {
        return post(LIST).param("name", name)
                .param("creativeUrl", url).param("budgetAmount", budget);
    }

    private void assertNotSaved() {
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM ads WHERE name = ?", Integer.class, name));
    }
}

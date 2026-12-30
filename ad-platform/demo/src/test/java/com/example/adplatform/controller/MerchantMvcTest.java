package com.example.adplatform.controller;

import java.math.BigDecimal;
import java.util.UUID;
import tools.jackson.databind.ObjectMapper;

import com.example.adplatform.AdFixture;
import com.example.adplatform.repository.AdRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Transactional
class MerchantMvcTest {

    private static final String LIST = "/api/advertiser/ads";
    private static final String IMG = "https://example.org/shoe.jpg";
    private static final String NEW_IMG = "https://example.org/new.jpg";
    @Autowired
    private MockMvc mvc;

    @Autowired
    private AdRepository ads;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManager em;

    private final MockHttpSession session = new MockHttpSession();
    private HttpHeaders auth;
    private HttpHeaders second;
    private CsrfToken csrf;
    private final String name = "submit-" + UUID.randomUUID();

    @BeforeEach
    void setUp() throws Exception {
        auth = LoginFixture.account(jdbc, "ADVERTISER", 1L);
        second = LoginFixture.account(jdbc, "ADVERTISER", 2L);
        var page = mvc.perform(get("/api/session").session(session).headers(auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        csrf = (CsrfToken) page.getRequest().getAttribute(CsrfToken.class.getName());
    }

    @Test
    void submitsPendingAd() throws Exception {
        mvc.perform(form(IMG, "12.50"))
                .andExpect(status().isCreated());
        BigDecimal budget = jdbc.queryForObject("""
                SELECT budget_amount FROM ads
                WHERE name = ? AND merchant_id = 1 AND status = 'PENDING' AND creative_url = ?
                """, BigDecimal.class, name, IMG);
        assertEquals(new BigDecimal("12.50"), budget);
        mvc.perform(get(LIST).headers(auth).param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(name)));
    }

    @Test
    void filtersMerchantAds() throws Exception {
        var own = AdFixture.pending(ads, 1L);
        var other = AdFixture.pending(ads, 2L);
        var pending = AdFixture.pending(ads, 1L);
        ads.rejectPendingAd(own.getId(), 0, "原因一");
        ads.rejectPendingAd(other.getId(), 0, "原因二");
        em.clear();

        mvc.perform(get(LIST).headers(auth).param("status", "REJECTED"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(own.getName())))
                .andExpect(content().string(not(containsString(other.getName()))))
                .andExpect(content().string(not(containsString(pending.getName()))));
        mvc.perform(get(LIST).headers(second).param("status", "REJECTED").param("merchantId", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(other.getName())))
                .andExpect(content().string(not(containsString(own.getName()))));
    }

    @Test
    void protectsMerchantList() throws Exception {
        var admin = LoginFixture.account(jdbc, "ADMIN", null);
        mvc.perform(get(LIST)).andExpect(status().isUnauthorized());
        mvc.perform(get(LIST).headers(admin)).andExpect(status().isForbidden());
        mvc.perform(draft(name, IMG, "10"))
                .andExpect(status().isUnauthorized());
        assertNotSaved();
    }

    @Test
    void usesLoginOwner() throws Exception {
        mvc.perform(draft(name, IMG, "10").headers(second).param("merchantId", "1"))
                .andExpect(status().isCreated());
        assertEquals(2L, jdbc.queryForObject("SELECT merchant_id FROM ads WHERE name = ?",
                Long.class, name));
        mvc.perform(get(LIST).headers(auth))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString(name))));
        mvc.perform(get(LIST).headers(second))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(name)));
    }

    @Test
    void guardsOtherShop() throws Exception {
        long first = rejected(1L);
        long own = rejected(2L);
        mvc.perform(get(LIST + "/" + first + "/edit").headers(second))
                .andExpect(status().isForbidden());
        mvc.perform(resubmit(first, NEW_IMG, "20").headers(second).param("merchantId", "1"))
                .andExpect(status().isForbidden());
        assertRejected(first);
        mvc.perform(get(LIST + "/" + own + "/edit").headers(second))
                .andExpect(status().isOk());
        mvc.perform(resubmit(own, NEW_IMG, "20").headers(second))
                .andExpect(jsonPath("$.savedId").value(own));
        assertEquals("PENDING", jdbc.queryForObject(
                "SELECT status FROM ads WHERE id = ? AND merchant_id = 2", String.class, own));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "0.001", "10000000000"})
    void blocksInvalidBudget(String budget) throws Exception {
        mvc.perform(form(IMG, budget))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("预算")));
        assertNotSaved();
    }

    @Test
    void requiresBudget() throws Exception {
        mvc.perform(draft(name, IMG, null).headers(auth))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("请填写预算")));
        assertNotSaved();
    }

    @Test
    void reportsBadNumber() throws Exception {
        mvc.perform(form(IMG, "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("预算格式不正确")));
        assertNotSaved();
    }

    @Test
    void requiresName() throws Exception {
        mvc.perform(draft(null, IMG, "1").headers(auth))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("广告名称应为")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ftp://example.org/img.jpg", "https://example.org:99999/img.jpg"})
    void blocksInvalidUrl(String url) throws Exception {
        mvc.perform(form(url, "5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("HTTP 或 HTTPS")));
        assertNotSaved();
    }

    @Test
    void listsStates() throws Exception {
        long own = rejected(1L);
        long other = rejected(2L);
        long pending = AdFixture.pending(ads, 1L).getId();
        long approved = AdFixture.pending(ads, 1L).getId();
        assertEquals(1, ads.approvePendingAd(approved, 0));
        em.clear();
        mvc.perform(get(LIST).headers(auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + own + " && @.status == 'REJECTED')]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.id == " + other + ")]").isEmpty())
                .andExpect(jsonPath("$[?(@.id == " + pending + " && @.status == 'PENDING')]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.id == " + approved + " && @.status == 'APPROVED')]").isNotEmpty())
                .andExpect(content().string(not(containsString(IMG))));
    }

    @Test
    void opensEditForm() throws Exception {
        long id = rejected(1L);
        String path = LIST + "/" + id + "/edit";
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        mvc.perform(get(path).headers(auth))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("图片不完整")))
                .andExpect(jsonPath("$.imgUrl").value(IMG))
                .andExpect(jsonPath("$.budget").value(10.0))
                .andExpect(jsonPath("$.merchantId").doesNotExist());
        assertRejected(id);
    }

    @Test
    void guardsEditPage() throws Exception {
        long other = rejected(2L);
        long pending = AdFixture.pending(ads, 1L).getId();
        var admin = LoginFixture.account(jdbc, "ADMIN", null);
        mvc.perform(get(LIST + "/" + other + "/edit").headers(auth))
                .andExpect(status().isForbidden());
        mvc.perform(get(LIST + "/" + pending + "/edit").headers(admin))
                .andExpect(status().isForbidden());
        mvc.perform(get(LIST + "/" + pending + "/edit").headers(auth))
                .andExpect(status().isConflict())
                .andExpect(content().string(containsString("审核状态已变化")));
        assertRejected(other);
    }

    @Test
    void resubmitsOnce() throws Exception {
        long id = rejected(1L);
        mvc.perform(resubmit(id, NEW_IMG, "25.50").headers(auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.savedId").value(id));
        mvc.perform(get(LIST + "?status=PENDING").session(session).headers(auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + id + " && @.status == 'PENDING')]").isNotEmpty());
        mvc.perform(resubmit(id, IMG, "1").headers(auth))
                .andExpect(status().isConflict())
                .andExpect(content().string(containsString("审核状态已变化")));

        assertEquals(1, jdbc.queryForObject("""
                SELECT COUNT(*) FROM ads WHERE id = ? AND merchant_id = 1
                AND status = 'PENDING' AND rejection_reason IS NULL
                AND creative_url = ? AND budget_amount = 25.50
                """, Integer.class, id, NEW_IMG));
    }

    @Test
    void blocksOtherMerchant() throws Exception {
        long id = rejected(2L);
        mvc.perform(resubmit(id, NEW_IMG, "25").headers(auth).param("merchantId", "2"))
                .andExpect(status().isForbidden());
        mvc.perform(resubmit(id, "bad", "abc").headers(auth))
                .andExpect(status().isForbidden());
        assertRejected(id);
    }

    @Test
    void hidesMissingAd() throws Exception {
        mvc.perform(resubmit(-1L, NEW_IMG, "25").headers(auth))
                .andExpect(status().isForbidden());
    }

    @Test
    void guardsSubmit() throws Exception {
        mvc.perform(post(LIST).headers(auth).param("name", name)
                        .param("creativeUrl", IMG).param("budgetAmount", "25"))
                .andExpect(status().isForbidden());
        assertNotSaved();
    }

    @Test
    void requiresLogin() throws Exception {
        long id = rejected(1L);
        mvc.perform(resubmit(id, NEW_IMG, "25")).andExpect(status().isUnauthorized());
        assertRejected(id);
    }

    @Test
    void blocksAdminEdit() throws Exception {
        long id = rejected(1L);
        var admin = LoginFixture.account(jdbc, "ADMIN", null);
        mvc.perform(resubmit(id, NEW_IMG, "25").headers(admin))
                .andExpect(status().isForbidden());
        assertRejected(id);
    }

    @Test
    void requiresCsrf() throws Exception {
        long id = rejected(1L);
        mvc.perform(post(LIST + "/" + id + "/resubmit").headers(auth)
                        .param("creativeUrl", NEW_IMG).param("budgetAmount", "25"))
                .andExpect(status().isForbidden());
        assertRejected(id);
    }

    @Test
    void blocksResubmitGet() throws Exception {
        long id = rejected(1L);
        mvc.perform(get(LIST + "/" + id + "/resubmit").headers(auth))
                .andExpect(status().isMethodNotAllowed());
        assertRejected(id);
    }

    @Test
    void reportsErrors() throws Exception {
        long id = rejected(1L);
        mvc.perform(resubmit(id, NEW_IMG, "abc").headers(auth))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("预算格式不正确")));
        mvc.perform(resubmit(id, "bad", "25").headers(auth))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("HTTP")));
        assertRejected(id);
    }

    private long rejected(long merchantId) {
        long id = AdFixture.pending(ads, merchantId).getId();
        assertEquals(1, ads.rejectPendingAd(id, 0, "图片不完整"));
        em.clear();
        return id;
    }

    private void assertRejected(long id) {
        assertEquals(1, jdbc.queryForObject("""
                SELECT COUNT(*) FROM ads WHERE id = ? AND status = 'REJECTED'
                AND rejection_reason = '图片不完整' AND creative_url = ? AND budget_amount = 10
                """, Integer.class, id, IMG));
    }

    private record Input(String name, String creativeUrl, String budgetAmount) {}

    private MockHttpServletRequestBuilder draft(String title, String url, String budget) {
        return send(LIST, new Input(title, url, budget));
    }

    private MockHttpServletRequestBuilder send(String path, Input input) {
        return post(path).session(session).header(csrf.getHeaderName(), csrf.getToken())
                .contentType("application/json").content(new ObjectMapper().writeValueAsString(input));
    }

    private MockHttpServletRequestBuilder resubmit(long id, String url, String budget) {
        return send(LIST + "/" + id + "/resubmit", new Input(null, url, budget));
    }

    private MockHttpServletRequestBuilder form(String url, String budget) {
        return draft(name, url, budget).headers(auth);
    }

    private void assertNotSaved() {
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM ads WHERE name = ?", Integer.class, name));
    }
}

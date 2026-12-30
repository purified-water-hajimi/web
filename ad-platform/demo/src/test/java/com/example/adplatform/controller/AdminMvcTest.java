package com.example.adplatform.controller;

import java.util.Map;

import com.example.adplatform.AdFixture;
import com.example.adplatform.domain.AdStatus;
import com.example.adplatform.entity.Ad;
import com.example.adplatform.repository.AdRepository;
import jakarta.persistence.EntityManager;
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
import org.springframework.test.context.transaction.AfterTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Transactional
class AdminMvcTest {

    private static final String PENDING = "/api/admin/ads/pending";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AdRepository ads;

    @Autowired
    private EntityManager em;

    @Autowired
    private JdbcTemplate jdbc;

    private final MockHttpSession session = new MockHttpSession();
    private HttpHeaders auth;
    private String name;
    private Long adId;
    private String path;

    @BeforeEach
    void setUp() {
        auth = LoginFixture.account(jdbc, "ADMIN", null);
        Ad ad = AdFixture.pending(ads, 1L);
        name = ad.getName();
        adId = ad.getId();
        path = "/api/admin/ads/" + adId + "/reject";
    }

    @Test
    void requiresLogin() throws Exception {
        mvc.perform(get(PENDING)).andExpect(status().isUnauthorized());
    }

    @Test
    void blocksMissingCsrf() throws Exception {
        mvc.perform(post(path).headers(auth).param("reason", "图片不清晰"))
                .andExpect(status().isForbidden());
        assertPending();
    }

    @Test
    void checksVersion() throws Exception {
        var csrf = formToken();
        for (String body : new String[]{"{}", "{\"version\":-1}"}) {
            mvc.perform(post(path.replace("/reject", "/approve")).headers(auth).session(session)
                            .header(csrf.getHeaderName(), csrf.getToken())
                            .contentType("application/json").content(body))
                    .andExpect(status().isBadRequest());
            assertPending();
        }
        mvc.perform(post(path).headers(auth).session(session)
                        .header(csrf.getHeaderName(), csrf.getToken()).contentType("application/json")
                        .content("{\"version\":9,\"reason\":\"旧页面\"}"))
                .andExpect(status().isConflict());
        assertPending();
    }

    @Test
    void approvesOnce() throws Exception {
        String url = "/api/admin/ads/" + adId + "/approve";
        var csrf = formToken();
        var req = post(url).headers(auth).session(session)
                .contentType("application/json").content("{\"version\":0}")
                .header(csrf.getHeaderName(), csrf.getToken());
        submit(req, 200, "广告已批准")
                .andExpect(content().string(not(containsString(name))));
        submit(req, 409, "广告已变化或已审核，请刷新待审核列表");
        assertEquals(AdStatus.APPROVED, ads.findById(adId).orElseThrow().getStatus());
    }

    @Test
    void blocksAdvertiser() throws Exception {
        var csrf = formToken();
        var merchant = LoginFixture.account(jdbc, "ADVERTISER", 1L);
        mvc.perform(get(PENDING).headers(merchant).session(session)).andExpect(status().isForbidden());
        mvc.perform(post(path).headers(merchant).session(session).param("reason", "测试")
                        .header(csrf.getHeaderName(), csrf.getToken()))
                .andExpect(status().isForbidden());
        assertPending();
    }

    @Test
    void requiresReason() throws Exception {
        submit(rejectForm(""), 400, "请填写拒绝原因")
                .andExpect(content().string(containsString(name)));
        assertPending();
    }

    @Test
    void rejectsBlankReason() throws Exception {
        submit(rejectForm("   "), 400, "请填写拒绝原因")
                .andExpect(content().string(containsString(name)));
        assertPending();
    }

    @Test
    void rejectsLongReason() throws Exception {
        submit(rejectForm("字".repeat(256)), 400, "拒绝原因最多 255 个字符")
                .andExpect(content().string(containsString(name)));
        assertPending();
    }

    @Test
    void matchesInputLimit() throws Exception {
        String emoji = "😀".repeat(128);
        submit(rejectForm(emoji), 400, "拒绝原因最多 255 个字符")
                .andExpect(content().string(containsString(name)));
        assertPending();
        String limit = "字".repeat(255);
        submit(rejectForm(limit), 200, "广告已拒绝");
        assertEquals(limit, ads.findById(adId).orElseThrow().getRejectionReason());
    }

    @Test
    void keepsFirstReason() throws Exception {
        String reason = "图片未显示完整商品-" + adId;
        var first = rejectForm("  " + reason + "  ");
        var retry = rejectForm("其他原因");
        submit(first, 200, "广告已拒绝")
                .andExpect(content().string(not(containsString(name))));
        submit(retry, 409, "广告已变化或已审核，请刷新待审核列表")
                .andExpect(content().string(not(containsString(name))));

        Ad ad = ads.findById(adId).orElseThrow();
        assertEquals(AdStatus.REJECTED, ad.getStatus());
        assertEquals(reason, ad.getRejectionReason());
        mvc.perform(get("/api/advertiser/ads").headers(LoginFixture.account(jdbc, "ADVERTISER", 1L))
                        .param("status", "REJECTED"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(name)))
                .andExpect(content().string(containsString(reason)));
    }

    private CsrfToken formToken() throws Exception {
        var page = mvc.perform(get("/api/session").session(session).headers(auth))
                .andExpect(status().isOk()).andReturn();
        return (CsrfToken) page.getRequest().getAttribute(CsrfToken.class.getName());
    }

    private MockHttpServletRequestBuilder rejectForm(String reason) throws Exception {
        var csrf = formToken();
        return post(path).session(session).headers(auth)
                .header(csrf.getHeaderName(), csrf.getToken())
                .contentType("application/json")
                .content(new ObjectMapper().writeValueAsString(Map.of("reason", reason, "version", 0)));
    }

    private ResultActions submit(MockHttpServletRequestBuilder req, int code, String msg) throws Exception {
        mvc.perform(req)
                .andExpect(status().is(code))
                .andExpect(jsonPath("$.message").value(msg));
        em.clear();
        return mvc.perform(get(PENDING).session(session).headers(auth))
                .andExpect(status().isOk());
    }

    private void assertPending() {
        em.clear();
        Ad ad = ads.findById(adId).orElseThrow();
        assertEquals(AdStatus.PENDING, ad.getStatus());
        assertNull(ad.getRejectionReason());
    }

    @AfterTransaction
    void verifyRollback() {
        if (adId != null) {
            assertFalse(ads.existsById(adId));
        }
    }
}

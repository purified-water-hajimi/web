package com.example.adplatform.controller;

import java.util.List;

import com.example.adplatform.AdFixture;
import com.example.adplatform.domain.AdStatus;
import com.example.adplatform.entity.Ad;
import com.example.adplatform.repository.AdRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.security.autoconfigure.SecurityProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.transaction.AfterTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.security.web.context.HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"spring.security.user.password=${random.uuid}",
        "ad.merchant.password=", "ad.second.password="})
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Transactional
class AdminAdControllerTest {

    private static final String PENDING = "/admin/ads/pending";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AdRepository ads;

    @Autowired
    private EntityManager em;

    @Autowired
    private SecurityProperties security;

    private final MockHttpSession session = new MockHttpSession();
    private final HttpHeaders auth = new HttpHeaders();
    private String name;
    private Long adId;
    private String path;

    @BeforeEach
    void setUp() {
        auth.setBasicAuth("admin", security.getUser().getPassword());
        Ad ad = AdFixture.pending(ads, 1L);
        name = ad.getName();
        adId = ad.getId();
        path = "/admin/ads/" + adId + "/reject";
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
    void approvesOnce() throws Exception {
        String url = "/admin/ads/" + adId + "/approve";
        var csrf = formToken(url);
        var req = post(url).headers(auth).session(session)
                .param(csrf.getParameterName(), csrf.getToken());
        submit(req, "广告已批准")
                .andExpect(content().string(not(containsString(name))));
        submit(req, "广告不存在或已被审核");
        assertEquals(AdStatus.APPROVED, ads.findById(adId).orElseThrow().getStatus());
    }

    @Test
    void blocksAdvertiser() throws Exception {
        var csrf = formToken(path);
        var user = UsernamePasswordAuthenticationToken.authenticated(
                "merchant", null, List.of(new SimpleGrantedAuthority("ROLE_ADVERTISER")));
        session.setAttribute(SPRING_SECURITY_CONTEXT_KEY, new SecurityContextImpl(user));
        mvc.perform(get(PENDING).session(session)).andExpect(status().isForbidden());
        mvc.perform(post(path).session(session).param("reason", "测试")
                        .param(csrf.getParameterName(), csrf.getToken()))
                .andExpect(status().isForbidden());
        assertPending();
    }

    @Test
    void requiresReason() throws Exception {
        submit(rejectForm(), "请填写拒绝原因")
                .andExpect(content().string(containsString(name)));
        assertPending();
    }

    @Test
    void rejectsBlankReason() throws Exception {
        submit(rejectForm().param("reason", "   "), "请填写拒绝原因")
                .andExpect(content().string(containsString(name)));
        assertPending();
    }

    @Test
    void rejectsLongReason() throws Exception {
        submit(rejectForm().param("reason", "字".repeat(256)), "拒绝原因最多 255 个字符")
                .andExpect(content().string(containsString(name)));
        assertPending();
    }

    @Test
    void matchesInputLimit() throws Exception {
        String emoji = "😀".repeat(128);
        submit(rejectForm().param("reason", emoji), "拒绝原因最多 255 个字符")
                .andExpect(content().string(containsString(name)));
        assertPending();
        String limit = "字".repeat(255);
        submit(rejectForm().param("reason", limit), "广告已拒绝");
        assertEquals(limit, ads.findById(adId).orElseThrow().getRejectionReason());
    }

    @Test
    void keepsFirstReason() throws Exception {
        String reason = "图片未显示完整商品-" + adId;
        var first = rejectForm();
        var retry = rejectForm();
        submit(first.param("reason", "  " + reason + "  "), "广告已拒绝")
                .andExpect(content().string(not(containsString(name))));
        submit(retry.param("reason", "其他原因"), "广告不存在或已被审核")
                .andExpect(content().string(not(containsString(name))));

        Ad ad = ads.findById(adId).orElseThrow();
        assertEquals(AdStatus.REJECTED, ad.getStatus());
        assertEquals(reason, ad.getRejectionReason());
        mvc.perform(get("/advertiser/ads").param("status", "REJECTED"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(name)))
                .andExpect(content().string(containsString(reason)));
    }

    private CsrfToken formToken(String url) throws Exception {
        var page = mvc.perform(get(PENDING).session(session).headers(auth))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(url)))
                .andExpect(content().string(containsString("name=\"reason\"")))
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andReturn();
        return (CsrfToken) page.getRequest().getAttribute(CsrfToken.class.getName());
    }

    private MockHttpServletRequestBuilder rejectForm() throws Exception {
        var csrf = formToken(path);
        return post(path).session(session).headers(auth)
                .param(csrf.getParameterName(), csrf.getToken());
    }

    private ResultActions submit(MockHttpServletRequestBuilder req, String msg) throws Exception {
        mvc.perform(req)
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(PENDING))
                .andExpect(flash().attribute("msg", msg));
        em.clear();
        return mvc.perform(get(PENDING).session(session).headers(auth))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(msg)));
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

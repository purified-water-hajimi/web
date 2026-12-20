package com.example.adplatform.web;

import java.math.BigDecimal;
import java.util.UUID;

import com.example.adplatform.domain.AdStatus;
import com.example.adplatform.persistence.Ad;
import com.example.adplatform.persistence.AdRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.security.user.password=${random.uuid}")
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
    private final String name = "review-" + UUID.randomUUID();
    private Long adId;
    private String path;

    @BeforeEach
    void setUp() {
        auth.setBasicAuth("admin", security.getUser().getPassword());
        Ad ad = new Ad(1L, name, "https://example.org/shoe.jpg", BigDecimal.TEN);
        adId = ads.saveAndFlush(ad).getId();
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

    private MockHttpServletRequestBuilder rejectForm() throws Exception {
        var page = mvc.perform(get(PENDING).session(session).headers(auth))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(path)))
                .andExpect(content().string(containsString("name=\"reason\"")))
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andReturn();
        var csrf = (CsrfToken) page.getRequest().getAttribute(CsrfToken.class.getName());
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

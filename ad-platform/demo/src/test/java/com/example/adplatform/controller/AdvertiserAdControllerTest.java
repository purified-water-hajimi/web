package com.example.adplatform.controller;

import java.math.BigDecimal;
import java.util.UUID;

import com.example.adplatform.AdFixture;
import com.example.adplatform.repository.AdRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.security.autoconfigure.SecurityProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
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
    private static final String NEW_IMG = "https://example.org/new.jpg";
    private static final String MERCHANT_PWD = UUID.randomUUID().toString();
    private static final String SECOND_PWD = UUID.randomUUID().toString();

    @DynamicPropertySource
    static void merchantConfig(DynamicPropertyRegistry props) {
        props.add("ad.merchant.password", () -> MERCHANT_PWD);
        props.add("ad.second.password", () -> SECOND_PWD);
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AdRepository ads;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManager em;

    @Autowired
    private SecurityProperties security;

    private final MockHttpSession session = new MockHttpSession();
    private final HttpHeaders auth = new HttpHeaders();
    private final HttpHeaders second = new HttpHeaders();
    private CsrfToken csrf;
    private final String name = "submit-" + UUID.randomUUID();

    @BeforeEach
    void setUp() throws Exception {
        auth.setBasicAuth("merchant", MERCHANT_PWD);
        second.setBasicAuth("merchant-b", SECOND_PWD);
        var page = mvc.perform(get(LIST).session(session).headers(auth))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andReturn();
        csrf = (CsrfToken) page.getRequest().getAttribute(CsrfToken.class.getName());
    }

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
        mvc.perform(get(LIST).headers(auth).param("status", "PENDING"))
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
        var admin = new HttpHeaders();
        admin.setBasicAuth("admin", security.getUser().getPassword());
        mvc.perform(get(LIST)).andExpect(status().isUnauthorized());
        mvc.perform(get(LIST).headers(admin)).andExpect(status().isForbidden());
        mvc.perform(postForm(LIST).param("name", name).param("creativeUrl", IMG)
                        .param("budgetAmount", "10"))
                .andExpect(status().isUnauthorized());
        assertNotSaved();
    }

    @Test
    void assignsOwnerFromLogin() throws Exception {
        mvc.perform(postForm(LIST).headers(second).param("merchantId", "1")
                        .param("name", name).param("creativeUrl", IMG).param("budgetAmount", "10"))
                .andExpect(status().isFound());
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
    void limitsSecondMerchant() throws Exception {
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
                .andExpect(redirectedUrl(LIST + "?status=PENDING"));
        assertEquals("PENDING", jdbc.queryForObject(
                "SELECT status FROM ads WHERE id = ? AND merchant_id = 2", String.class, own));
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
        mvc.perform(postForm(LIST).headers(auth).param("name", name).param("creativeUrl", IMG))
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
        mvc.perform(postForm(LIST).headers(auth).param("creativeUrl", IMG).param("budgetAmount", "1"))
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

    @Test
    void showsOnlyRejectedLinks() throws Exception {
        long own = rejected(1L);
        long other = rejected(2L);
        long pending = AdFixture.pending(ads, 1L).getId();
        long approved = AdFixture.pending(ads, 1L).getId();
        assertEquals(1, ads.approvePendingAd(approved));
        em.clear();
        mvc.perform(get(LIST).headers(auth))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(LIST + "/" + own + "/edit")))
                .andExpect(content().string(not(containsString(LIST + "/" + other + "/edit"))))
                .andExpect(content().string(not(containsString(LIST + "/" + pending + "/edit"))))
                .andExpect(content().string(not(containsString(LIST + "/" + approved + "/edit"))))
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
                .andExpect(content().string(containsString("action=\"" + LIST + "/" + id + "/resubmit\"")))
                .andExpect(content().string(containsString("value=\"" + IMG + "\"")))
                .andExpect(content().string(containsString("value=\"10.00\"")))
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(not(containsString("name=\"name\""))));
        assertRejected(id);
    }

    @Test
    void guardsEditPage() throws Exception {
        long other = rejected(2L);
        long pending = AdFixture.pending(ads, 1L).getId();
        var admin = new HttpHeaders();
        admin.setBasicAuth("admin", security.getUser().getPassword());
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
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LIST + "?status=PENDING"))
                .andExpect(flash().attribute("savedId", id));
        mvc.perform(get(LIST + "?status=PENDING").session(session).headers(auth))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("广告 #" + id + " 已重新提交")))
                .andExpect(content().string(not(containsString(LIST + "/" + id + "/edit"))));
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
    void protectsNewSubmission() throws Exception {
        mvc.perform(post(LIST).headers(auth).param("name", name)
                        .param("creativeUrl", IMG).param("budgetAmount", "25"))
                .andExpect(status().isForbidden());
        assertNotSaved();
    }

    @Test
    void requiresMerchantLogin() throws Exception {
        long id = rejected(1L);
        mvc.perform(resubmit(id, NEW_IMG, "25")).andExpect(status().isUnauthorized());
        assertRejected(id);
    }

    @Test
    void blocksAdminResubmit() throws Exception {
        long id = rejected(1L);
        var admin = new HttpHeaders();
        admin.setBasicAuth("admin", security.getUser().getPassword());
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
    void keepsInvalidInput() throws Exception {
        long id = rejected(1L);
        mvc.perform(resubmit(id, NEW_IMG, "abc").headers(auth))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("advertiser/ads"))
                .andExpect(model().attribute("resubmitError", containsString("预算格式")))
                .andExpect(model().attribute("editId", id))
                .andExpect(model().attribute("editUrl", NEW_IMG))
                .andExpect(content().string(containsString("预算格式不正确")))
                .andExpect(content().string(containsString("value=\"abc\"")))
                .andExpect(content().string(containsString("value=\"" + NEW_IMG + "\"")))
                .andExpect(model().attribute("editBudget", "abc"));
        mvc.perform(resubmit(id, "bad", "25").headers(auth))
                .andExpect(status().isBadRequest())
                .andExpect(model().attribute("resubmitError", containsString("HTTP")));
        assertRejected(id);
    }

    private long rejected(long merchantId) {
        long id = AdFixture.pending(ads, merchantId).getId();
        assertEquals(1, ads.rejectPendingAd(id, "图片不完整"));
        em.clear();
        return id;
    }

    private void assertRejected(long id) {
        assertEquals(1, jdbc.queryForObject("""
                SELECT COUNT(*) FROM ads WHERE id = ? AND status = 'REJECTED'
                AND rejection_reason = '图片不完整' AND creative_url = ? AND budget_amount = 10
                """, Integer.class, id, IMG));
    }

    private MockHttpServletRequestBuilder postForm(String path) {
        return post(path).session(session).param(csrf.getParameterName(), csrf.getToken());
    }

    private MockHttpServletRequestBuilder resubmit(long id, String url, String budget) {
        return postForm(LIST + "/" + id + "/resubmit")
                .param("creativeUrl", url).param("budgetAmount", budget);
    }

    private MockHttpServletRequestBuilder form(String url, String budget) {
        return postForm(LIST).headers(auth).param("name", name)
                .param("creativeUrl", url).param("budgetAmount", budget);
    }

    private void assertNotSaved() {
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM ads WHERE name = ?", Integer.class, name));
    }
}

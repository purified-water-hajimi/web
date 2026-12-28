package com.example.shop;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Transactional
class SellerTest {
    static final String PATH = "/seller/products";
    static final String ITEM = """
            {"name":"试卖球鞋","category":"运动鞋","price":"99.90","owner":"other"}
            """;
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    @Autowired PasswordEncoder encoder;
    @MockitoBean PlatformClient client;
    MockHttpSession session = new MockHttpSession();

    MockHttpServletRequestBuilder write(String path) throws Exception {
        var req = mvc.perform(get("/seller/session").session(session)).andReturn().getRequest();
        var csrf = (CsrfToken) req.getAttribute(CsrfToken.class.getName());
        return post(path).session(session).header(csrf.getHeaderName(), csrf.getToken());
    }

    void login() throws Exception {
        String pwd = UUID.randomUUID().toString();
        db.update("INSERT INTO sellers(login,pass_hash) VALUES (?,?)", "tester", encoder.encode(pwd));
        mvc.perform(write("/seller/login").param("username", "tester").param("password", pwd))
                .andExpect(status().isNoContent());
    }

    void seller() throws Exception {
        String pwd = UUID.randomUUID().toString();
        db.update("UPDATE sellers SET pass_hash=? WHERE login='seller'", encoder.encode(pwd));
        mvc.perform(write("/seller/login").param("username", "seller").param("password", pwd))
                .andExpect(status().isNoContent());
    }

    @Test
    void editsAd() throws Exception {
        seller();
        String path = PATH + "/1/ads/42/resubmit";
        String body = """
                {"creativeUrl":"https://example.org/b.png","budgetAmount":"35","productId":2,"adId":7}
                """;
        mvc.perform(post(path).session(session).contentType("application/json").content(body))
                .andExpect(status().isForbidden());
        var edit = new PlatformClient.Edit(1L, "https://example.org/b.png", "35");
        when(client.resubmit(42L, edit)).thenReturn(true, false);
        mvc.perform(write(path).contentType("application/json").content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.adId").value(42))
                .andExpect(jsonPath("$.status").value("PENDING"));
        mvc.perform(write(path).contentType("application/json").content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void blocksEdits() throws Exception {
        seller();
        String path = PATH + "/1/ads/42/resubmit";
        String body = """
                {"creativeUrl":"https://example.org/b.png","budgetAmount":"35"}
                """;
        for (var bad : new String[]{body.replace("35", "-1"), body.replace("https:", "file:")}) {
            mvc.perform(write(path).contentType("application/json").content(bad))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(write(PATH + "/1/hide")).andExpect(status().isNoContent());
        mvc.perform(write(path).contentType("application/json").content(body)).andExpect(status().isBadRequest());
        verifyNoInteractions(client);
    }

    @Test
    void guardsReviews() throws Exception {
        String path = PATH + "/1/ads";
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        login();
        mvc.perform(get(path).session(session)).andExpect(status().isNotFound());
        verifyNoInteractions(client);
    }

    @Test
    void retriesReviews() throws Exception {
        seller();
        mvc.perform(write(PATH + "/1/hide")).andExpect(status().isNoContent());
        when(client.reviews(1L)).thenThrow(new IllegalStateException("查询失败"))
                .thenReturn(new PlatformClient.Review[0]);
        String path = PATH + "/1/ads";
        mvc.perform(get(path).session(session)).andExpect(status().isBadGateway());
        mvc.perform(get(path).session(session)).andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void validatesAds() throws Exception {
        seller();
        var key = UUID.randomUUID();
        String path = PATH + "/1/ads";
        String body = """
                {"requestId":"%s","budgetAmount":"30","creativeUrl":"https://example.org/a.png",
                 "category":"衣服","name":"伪造名称","merchantId":2}
                """.formatted(key);
        for (var bad : new String[]{body.replace("https:", "file:"), body.replace("\"30\"", "\"-1\"")}) {
            mvc.perform(write(path).contentType("application/json").content(bad)).andExpect(status().isBadRequest());
        }
        mvc.perform(write(PATH + "/1/hide")).andExpect(status().isNoContent());
        mvc.perform(write(path).contentType("application/json").content(body)).andExpect(status().isBadRequest());
        verifyNoInteractions(client);
        mvc.perform(write(PATH + "/1/show")).andExpect(status().isNoContent());
        var draft = new PlatformClient.Draft(key, 1L, "轻量网面跑鞋", "运动鞋", "https://example.org/a.png", "30");
        when(client.submit(draft)).thenThrow(new IllegalStateException("未确认平台结果"))
                .thenReturn(new PlatformClient.Receipt(42L, "PENDING", "广告已提交"));
        mvc.perform(write(path).contentType("application/json").content(body)).andExpect(status().isBadGateway());
        mvc.perform(write(path).contentType("application/json").content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.adId").value(42))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void blocksForeignAd() throws Exception {
        login();
        mvc.perform(write(PATH + "/1/ads/42/resubmit").contentType("application/json").content("{}"))
                .andExpect(status().isNotFound());
        mvc.perform(write(PATH + "/1/ads").contentType("application/json")
                .content("""
                        {"requestId":"c832b031-6dc0-4edf-8527-37efa6ea0e32",
                         "creativeUrl":"https://example.org/a.png","budgetAmount":"30"}
                        """)).andExpect(status().isNotFound());
        verifyNoInteractions(client);
    }

    @Test
    void managesProduct() throws Exception {
        login();
        mvc.perform(write(PATH).contentType("application/json").content(ITEM)).andExpect(status().isCreated());
        long id = db.queryForObject("SELECT id FROM products WHERE owner='tester'", Long.class);
        mvc.perform(get(PATH).session(session)).andExpect(jsonPath("$.items.length()").value(1));
        mvc.perform(write(PATH + "/" + id).contentType("application/json").content(ITEM.replace("99.90","89")))
                .andExpect(status().isNoContent());
        mvc.perform(write(PATH + "/" + id + "/hide")).andExpect(status().isNoContent());
        mvc.perform(post("/products/" + id + "/views").contentType("application/json")
                .content("{\"visitor\":\"demo-a\"}")).andExpect(status().isNotFound());
        verifyNoInteractions(client);
        mvc.perform(write(PATH + "/" + id + "/show")).andExpect(status().isNoContent());
        mvc.perform(get("/products")).andExpect(jsonPath("$[?(@.price == 89)]").isNotEmpty());
    }

    @Test
    void invalidProduct() throws Exception {
        login();
        for (String bad : new String[]{ITEM.replace("99.90", "-1"), ITEM.replace("99.90", "0.001"),
                ITEM.replace("运动鞋", "未知"), ITEM.replace("试卖球鞋", " ")}) {
            mvc.perform(write(PATH).contentType("application/json").content(bad))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(get(PATH).session(session)).andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    void wrongPassword() throws Exception {
        mvc.perform(write("/seller/login").param("username", "invalid").param("password", "wrong"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get(PATH).session(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void guardsProducts() throws Exception {
        mvc.perform(get(PATH)).andExpect(status().isUnauthorized());
        login();
        mvc.perform(post(PATH).session(session).contentType("application/json").content(ITEM))
                .andExpect(status().isForbidden());
        mvc.perform(write(PATH + "/1/hide")).andExpect(status().isNotFound());
        mvc.perform(write(PATH + "/1").contentType("application/json").content(ITEM))
                .andExpect(status().isNotFound());
        assertEquals("轻量网面跑鞋", db.queryForObject("SELECT name FROM products WHERE id=1", String.class));
    }
}

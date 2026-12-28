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
    @MockitoBean ViewClient client;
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

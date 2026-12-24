package com.example.news;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class NewsTest {
    @Autowired MockMvc mvc;
    @MockitoBean AdClient client;

    @Test
    void readsNews() throws Exception {
        mvc.perform(get("/api/stories")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").isNotEmpty());
        verifyNoInteractions(client);
    }

    @Test
    void invalidVisitor() throws Exception {
        mvc.perform(post("/api/ad").param("visitor", "bad name")).andExpect(status().isBadRequest());
        verifyNoInteractions(client);
    }

    @Test
    void emptySlot() throws Exception {
        when(client.fetch("demo-b")).thenReturn(new AdClient.Ad(false, null, null, null));
        mvc.perform(post("/api/ad").param("visitor", "demo-b")).andExpect(jsonPath("$.filled").value(false));
        mvc.perform(get("/api/stories")).andExpect(status().isOk());
    }

    @Test
    void guardsEvent() throws Exception {
        mvc.perform(post("/api/events").contentType("application/json")
                .content("""
                        {"deliveryId":"foreign","type":"view"}
                        """)).andExpect(status().isForbidden());
        verifyNoInteractions(client);
    }

    @Test
    void forwardsVisitor() throws Exception {
        when(client.fetch("demo-a")).thenReturn(new AdClient.Ad(true, "abc", "跑鞋", "https://example.org/a.png"));
        mvc.perform(post("/api/ad").param("visitor", "demo-a"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("跑鞋"));
    }
}

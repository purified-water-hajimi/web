package com.example.feed;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FeedTest {
    @Autowired MockMvc mvc;
    @MockitoBean AdClient client;

    @Test
    void publishesPost() throws Exception {
        mvc.perform(post("/api/posts").param("visitor", "demo-a").param("body", "晚风")
                .param("art", "bay")).andExpect(status().isCreated());
        mvc.perform(get("/api/posts").param("visitor", "demo-b"))
                .andExpect(jsonPath("$[0].body").value("晚风"))
                .andExpect(jsonPath("$[0].art").value("bay"));
    }

    @Test
    void likesOnce() throws Exception {
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/api/posts/3/like").param("visitor", "demo-a").param("liked", "true"))
                    .andExpect(status().isOk());
        }
        mvc.perform(get("/api/posts").param("visitor", "demo-b"))
                .andExpect(jsonPath("$[0].likes").value(1)).andExpect(jsonPath("$[0].liked").value(false));
        mvc.perform(get("/api/posts").param("visitor", "demo-a"))
                .andExpect(jsonPath("$[0].liked").value(true));
    }

    @Test
    void rejectsInput() throws Exception {
        mvc.perform(post("/api/posts").param("visitor", "demo-a").param("body", " "))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/posts").param("visitor", "demo-a").param("body", "test")
                .param("art", "../private")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/ad").param("visitor", "other")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/posts/0/like").param("visitor", "demo-a").param("liked", "true"))
                .andExpect(status().isNotFound());
        verifyNoInteractions(client);
    }

    @Test
    void sharesReplies() throws Exception {
        mvc.perform(post("/api/posts/3/replies").param("visitor", "demo-b").param("body", "好看"))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/posts/3/replies")).andExpect(jsonPath("$[0].body").value("好看"));
        mvc.perform(post("/api/events").contentType("application/json")
                .content("""
                        {"deliveryId":"foreign","type":"view"}
                        """)).andExpect(status().isForbidden());
    }

    @Test
    void forwardsAd() throws Exception {
        when(client.fetch("demo-a")).thenReturn(new AdClient.Ad(true, "abc", "跑鞋", "https://example.org/a.png"));
        mvc.perform(post("/api/ad").param("visitor", "demo-a"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("跑鞋"));
    }
}

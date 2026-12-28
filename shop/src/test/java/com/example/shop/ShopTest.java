package com.example.shop;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ShopTest {

    @Autowired MockMvc mvc;
    @Autowired ProductMapper products;
    @MockitoBean PlatformClient client;

    @Test
    void readsProduct() throws Exception {
        mvc.perform(get("/products")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("运动鞋"));
    }

    @Test
    void reportsView() throws Exception {
        var shoe = products.find(1);
        assertEquals("运动鞋", shoe.category());
        when(client.send("demo-a", shoe)).thenReturn(true);
        mvc.perform(post("/products/1/views").contentType("application/json")
                        .content("{\"visitor\":\"demo-a\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.reported").value(true));
        verify(client).send("demo-a", shoe);
    }

    @Test
    void rejectsInvalid() throws Exception {
        mvc.perform(post("/products/1/views").contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/products/99/views").contentType("application/json")
                .content("{\"visitor\":\"demo-b\"}")).andExpect(status().isNotFound());
        verifyNoInteractions(client);
    }

    @Test
    void keepsDetail() throws Exception {
        mvc.perform(post("/products/2/views").contentType("application/json")
                        .content("{\"visitor\":\"demo-b\",\"category\":\"运动鞋\"}"))
                .andExpect(jsonPath("$.product.category").value("衣服"))
                .andExpect(jsonPath("$.reported").value(false));
        verify(client).send("demo-b", products.find(2));
    }
}

package com.larkspan.orders.api;

import com.larkspan.orders.catalog.CatalogClient;
import com.larkspan.orders.domain.Order;
import com.larkspan.orders.domain.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    OrderService orders;

    @MockBean
    CatalogClient catalog;

    @Test
    void placesAnOrder() throws Exception {
        when(orders.place(eq("C-100245"), eq("web"), anyList()))
                .thenReturn(new Order("LK-00100001", "C-100245", "web", 38900));

        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content("""
                        {"customerRef": "C-100245", "channel": "web",
                         "lines": [{"sku": "TNT-2P-ULTRA", "quantity": 1}]}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderNumber").value("LK-00100001"))
                .andExpect(jsonPath("$.status").value("PLACED"));
    }

    @Test
    void refusesALineWithoutAQuantity() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content("""
                        {"customerRef": "C-100245", "channel": "web",
                         "lines": [{"sku": "TNT-2P-ULTRA", "quantity": 0}]}"""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void anUnknownOrderIs404() throws Exception {
        when(orders.find("LK-99999999")).thenReturn(Optional.empty());
        mvc.perform(get("/api/orders/LK-99999999")).andExpect(status().isNotFound());
    }

    @Test
    void cancellingAShippedOrderIsAConflict() throws Exception {
        when(orders.cancel("LK-00100001")).thenReturn(false);
        mvc.perform(post("/api/orders/LK-00100001/cancel")).andExpect(status().isConflict());
    }
}

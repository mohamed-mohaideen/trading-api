package com.trading.api.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trading.api.dto.PlaceOrderRequest;
import com.trading.api.model.OrderSide;
import com.trading.api.model.OrderStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class OrderControllerIntegrationTest {

    @Autowired MockMvc       mvc;
    @Autowired ObjectMapper  mapper;

    @Test
    @DisplayName("Full happy path: place → fill → portfolio updated")
    void placeAndFill_happyPath() throws Exception {
        // 1. Place BUY order
        PlaceOrderRequest req = new PlaceOrderRequest();
        req.setTraderId("T001"); req.setStock("AAPL");
        req.setSector("TECH");   req.setQuantity(50);
        req.setSide(OrderSide.BUY);

        MvcResult placed = mvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();

        Long orderId = mapper.readTree(placed.getResponse().getContentAsString())
                             .get("id").asLong();

        // 2. Fill it
        mvc.perform(patch("/api/orders/" + orderId + "/fill"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FILLED"));

        // 3. Check portfolio reflects the buy
        mvc.perform(get("/api/traders/T001/portfolio"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.positions.AAPL").value(50))
                .andExpect(jsonPath("$.sectorBreakdown.TECH").value(50));
    }

    @Test
    @DisplayName("Pending order limit: 4th pending order is rejected")
    void pendingLimit_fourthOrderRejected() throws Exception {
        for (int i = 0; i < 3; i++) {
            placeOrder("T002", "STOCK" + i, "TECH", 10, OrderSide.BUY);
        }
        mvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(order("T002", "STOCK4", "TECH", 10, OrderSide.BUY))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("pending orders")));
    }

    @Test
    @DisplayName("Cancel a FILLED order returns 422 with clear error")
    void cancelFilledOrder_returns422() throws Exception {
        PlaceOrderRequest req = order("T003", "AAPL", "TECH", 10, OrderSide.BUY);
        MvcResult placed = mvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andReturn();
        Long id = mapper.readTree(placed.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(patch("/api/orders/" + id + "/fill")).andExpect(status().isOk());

        mvc.perform(patch("/api/orders/" + id + "/cancel"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("SELL rejected when no holdings exist")
    void sellWithNoHoldings_rejected() throws Exception {
        mvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(order("T004", "AAPL", "TECH", 10, OrderSide.SELL))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Insufficient")));
    }

    @Test
    @DisplayName("Validation: missing fields returns 400")
    void validation_missingFields_returns400() throws Exception {
        mvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    private void placeOrder(String trader, String stock, String sector, int qty, OrderSide side)
            throws Exception {
        mvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(order(trader, stock, sector, qty, side))))
                .andExpect(status().isCreated());
    }

    private PlaceOrderRequest order(String trader, String stock, String sector, int qty, OrderSide side) {
        PlaceOrderRequest r = new PlaceOrderRequest();
        r.setTraderId(trader); r.setStock(stock);
        r.setSector(sector);   r.setQuantity(qty);
        r.setSide(side);
        return r;
    }
}

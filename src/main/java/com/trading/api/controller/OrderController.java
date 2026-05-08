package com.trading.api.controller;

import com.trading.api.dto.OrderResponse;
import com.trading.api.dto.PlaceOrderRequest;
import com.trading.api.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse place(@RequestBody @Valid PlaceOrderRequest request) {
        return orderService.placeOrder(request);
    }

    @PatchMapping("/{id}/fill")
    public OrderResponse fill(@PathVariable Long id) {
        return orderService.fillOrder(id);
    }

    @PatchMapping("/{id}/cancel")
    public OrderResponse cancel(@PathVariable Long id) {
        return orderService.cancelOrder(id);
    }
}

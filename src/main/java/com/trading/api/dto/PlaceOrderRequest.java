package com.trading.api.dto;

import com.trading.api.model.OrderSide;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class PlaceOrderRequest {

    @NotBlank(message = "traderId is required")
    private String traderId;

    @NotBlank(message = "stock is required")
    private String stock;

    @NotBlank(message = "sector is required")
    private String sector;

    @Positive(message = "quantity must be positive")
    private int quantity;

    @NotNull(message = "side is required (BUY or SELL)")
    private OrderSide side;
}

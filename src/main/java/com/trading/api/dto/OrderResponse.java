package com.trading.api.dto;

import com.trading.api.model.Order;
import com.trading.api.model.OrderSide;
import com.trading.api.model.OrderStatus;
import lombok.Data;

import java.time.Instant;

@Data
public class OrderResponse {

    private Long        id;
    private String      traderId;
    private String      stock;
    private String      sector;
    private int         quantity;
    private OrderSide   side;
    private OrderStatus status;
    private Instant     createdAt;
    private Instant     updatedAt;

    public static OrderResponse from(Order order) {
        OrderResponse r = new OrderResponse();
        r.id        = order.getId();
        r.traderId  = order.getTraderId();
        r.stock     = order.getStock();
        r.sector    = order.getSector();
        r.quantity  = order.getQuantity();
        r.side      = order.getSide();
        r.status    = order.getStatus();
        r.createdAt = order.getCreatedAt();
        r.updatedAt = order.getUpdatedAt();
        return r;
    }
}

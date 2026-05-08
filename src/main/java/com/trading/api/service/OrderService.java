package com.trading.api.service;

import com.trading.api.dto.OrderResponse;
import com.trading.api.dto.PlaceOrderRequest;
import com.trading.api.exception.BusinessRuleException;
import com.trading.api.exception.ResourceNotFoundException;
import com.trading.api.model.*;
import com.trading.api.repository.OrderRepository;
import com.trading.api.repository.PortfolioPositionRepository;
import com.trading.api.repository.TraderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderService {

    private static final int MAX_PENDING_ORDERS = 3;

    private final OrderRepository             orderRepository;
    private final PortfolioPositionRepository positionRepository;
    private final TraderRepository            traderRepository;

    @Transactional
    public OrderResponse placeOrder(PlaceOrderRequest req) {
        ensureTraderExists(req.getTraderId());

        int pending = orderRepository.countByTraderIdAndStatus(req.getTraderId(), OrderStatus.PENDING);
        if (pending >= MAX_PENDING_ORDERS) {
            throw new BusinessRuleException(
                    "Trader " + req.getTraderId() + " already has " + MAX_PENDING_ORDERS + " pending orders");
        }

        if (req.getSide() == OrderSide.SELL) {
            validateSellHolding(req.getTraderId(), req.getStock(), req.getQuantity());
        }

        Order order = new Order(req.getTraderId(), req.getStock(), req.getSector(),
                                req.getQuantity(), req.getSide());
        return OrderResponse.from(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse fillOrder(Long orderId) {
        Order order = orderRepository.findByIdWithLock(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        requirePending(order);

        if (order.getSide() == OrderSide.BUY) {
            applyBuy(order);
        } else {
            applySell(order);
        }

        order.setStatus(OrderStatus.FILLED);
        return OrderResponse.from(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse cancelOrder(Long orderId) {
        Order order = orderRepository.findByIdWithLock(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        requirePending(order);

        order.setStatus(OrderStatus.CANCELLED);
        return OrderResponse.from(orderRepository.save(order));
    }

    private void ensureTraderExists(String traderId) {
        if (!traderRepository.existsById(traderId)) {
            traderRepository.save(new Trader(traderId));
        }
    }

    private void requirePending(Order order) {
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new BusinessRuleException(
                    "Order " + order.getId() + " is " + order.getStatus() + " and cannot be modified");
        }
    }

    private void validateSellHolding(String traderId, String stock, int quantity) {
        int held = positionRepository.findByTraderIdAndStock(traderId, stock)
                .map(PortfolioPosition::getQuantity)
                .orElse(0);
        if (held < quantity) {
            throw new BusinessRuleException(
                    "Insufficient shares: trader holds " + held + " of " + stock +
                    ", attempted to SELL " + quantity);
        }
    }

    private void applyBuy(Order order) {
        PortfolioPosition pos = positionRepository
                .findByTraderIdAndStockWithLock(order.getTraderId(), order.getStock())
                .orElse(new PortfolioPosition(order.getTraderId(), order.getStock(),
                                              order.getSector(), 0));
        pos.setQuantity(pos.getQuantity() + order.getQuantity());
        positionRepository.save(pos);
    }

    private void applySell(Order order) {
        PortfolioPosition pos = positionRepository
                .findByTraderIdAndStockWithLock(order.getTraderId(), order.getStock())
                .orElseThrow(() -> new BusinessRuleException(
                        "No position found for " + order.getStock()));

        int newQty = pos.getQuantity() - order.getQuantity();
        if (newQty < 0) {
            throw new BusinessRuleException("Insufficient shares at fill time for " + order.getStock());
        }
        pos.setQuantity(newQty);
        positionRepository.save(pos);
    }
}

package com.trading.api.service;

import com.trading.api.dto.OrderResponse;
import com.trading.api.dto.PlaceOrderRequest;
import com.trading.api.exception.BusinessRuleException;
import com.trading.api.exception.ResourceNotFoundException;
import com.trading.api.model.*;
import com.trading.api.repository.OrderRepository;
import com.trading.api.repository.PortfolioPositionRepository;
import com.trading.api.repository.TraderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock private OrderRepository             orderRepository;
    @Mock private PortfolioPositionRepository positionRepository;
    @Mock private TraderRepository            traderRepository;

    @InjectMocks private OrderService orderService;

    private PlaceOrderRequest buyRequest;

    @BeforeEach
    void setUp() {
        buyRequest = new PlaceOrderRequest();
        buyRequest.setTraderId("T001");
        buyRequest.setStock("AAPL");
        buyRequest.setSector("TECH");
        buyRequest.setQuantity(50);
        buyRequest.setSide(OrderSide.BUY);
    }

    @Test
    @DisplayName("Placing a BUY order succeeds when trader has < 3 pending orders")
    void placeOrder_buy_success() {
        when(traderRepository.existsById("T001")).thenReturn(true);
        when(orderRepository.countByTraderIdAndStatus("T001", OrderStatus.PENDING)).thenReturn(0);

        Order saved = new Order("T001", "AAPL", "TECH", 50, OrderSide.BUY);
        saved.setStatus(OrderStatus.PENDING);
        when(orderRepository.save(any(Order.class))).thenReturn(saved);

        OrderResponse response = orderService.placeOrder(buyRequest);

        assertThat(response.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(response.getSide()).isEqualTo(OrderSide.BUY);
    }

    @Test
    @DisplayName("Placing an order when 3 are already pending throws BusinessRuleException")
    void placeOrder_exceedsPendingLimit_throws() {
        when(traderRepository.existsById("T001")).thenReturn(true);
        when(orderRepository.countByTraderIdAndStatus("T001", OrderStatus.PENDING)).thenReturn(3);

        assertThatThrownBy(() -> orderService.placeOrder(buyRequest))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("3 pending orders");
    }

    @Test
    @DisplayName("SELL order rejected when trader holds insufficient shares")
    void placeOrder_sell_insufficientShares_throws() {
        PlaceOrderRequest sellReq = new PlaceOrderRequest();
        sellReq.setTraderId("T001"); sellReq.setStock("AAPL");
        sellReq.setSector("TECH");   sellReq.setQuantity(100);
        sellReq.setSide(OrderSide.SELL);

        when(traderRepository.existsById("T001")).thenReturn(true);
        when(orderRepository.countByTraderIdAndStatus("T001", OrderStatus.PENDING)).thenReturn(0);
        when(positionRepository.findByTraderIdAndStock("T001", "AAPL"))
                .thenReturn(Optional.of(position("T001", "AAPL", 50)));

        assertThatThrownBy(() -> orderService.placeOrder(sellReq))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Insufficient shares");
    }

    @Test
    @DisplayName("SELL order accepted when trader holds enough shares")
    void placeOrder_sell_sufficientShares_success() {
        PlaceOrderRequest sellReq = new PlaceOrderRequest();
        sellReq.setTraderId("T001"); sellReq.setStock("AAPL");
        sellReq.setSector("TECH");   sellReq.setQuantity(50);
        sellReq.setSide(OrderSide.SELL);

        when(traderRepository.existsById("T001")).thenReturn(true);
        when(orderRepository.countByTraderIdAndStatus("T001", OrderStatus.PENDING)).thenReturn(0);
        when(positionRepository.findByTraderIdAndStock("T001", "AAPL"))
                .thenReturn(Optional.of(position("T001", "AAPL", 100)));

        Order saved = new Order("T001", "AAPL", "TECH", 50, OrderSide.SELL);
        saved.setStatus(OrderStatus.PENDING);
        when(orderRepository.save(any())).thenReturn(saved);

        OrderResponse response = orderService.placeOrder(sellReq);
        assertThat(response.getSide()).isEqualTo(OrderSide.SELL);
    }

    @Test
    @DisplayName("Filling a PENDING BUY order transitions it to FILLED")
    void fillOrder_pendingBuy_filled() {
        Order order = pendingOrder(1L, OrderSide.BUY, 50);
        when(orderRepository.findByIdWithLock(1L)).thenReturn(Optional.of(order));
        when(positionRepository.findByTraderIdAndStockWithLock(anyString(), anyString()))
                .thenReturn(Optional.empty());

        Order filledOrder = pendingOrder(1L, OrderSide.BUY, 50);
        filledOrder.setStatus(OrderStatus.FILLED);
        when(orderRepository.save(any())).thenReturn(filledOrder);

        OrderResponse response = orderService.fillOrder(1L);
        assertThat(response.getStatus()).isEqualTo(OrderStatus.FILLED);
    }

    @Test
    @DisplayName("Filling a non-existent order throws ResourceNotFoundException")
    void fillOrder_notFound_throws() {
        when(orderRepository.findByIdWithLock(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.fillOrder(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Filling a CANCELLED order throws BusinessRuleException")
    void fillOrder_alreadyCancelled_throws() {
        Order cancelled = pendingOrder(1L, OrderSide.BUY, 50);
        cancelled.setStatus(OrderStatus.CANCELLED);
        when(orderRepository.findByIdWithLock(1L)).thenReturn(Optional.of(cancelled));

        assertThatThrownBy(() -> orderService.fillOrder(1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("CANCELLED");
    }

    @Test
    @DisplayName("Cancelling a PENDING order transitions it to CANCELLED")
    void cancelOrder_pending_cancelled() {
        Order order = pendingOrder(1L, OrderSide.BUY, 50);
        when(orderRepository.findByIdWithLock(1L)).thenReturn(Optional.of(order));

        Order cancelledOrder = pendingOrder(1L, OrderSide.BUY, 50);
        cancelledOrder.setStatus(OrderStatus.CANCELLED);
        when(orderRepository.save(any())).thenReturn(cancelledOrder);

        OrderResponse response = orderService.cancelOrder(1L);
        assertThat(response.getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    @DisplayName("Cancelling a FILLED order throws BusinessRuleException with clear message")
    void cancelOrder_alreadyFilled_throws() {
        Order filled = pendingOrder(1L, OrderSide.BUY, 50);
        filled.setStatus(OrderStatus.FILLED);
        when(orderRepository.findByIdWithLock(1L)).thenReturn(Optional.of(filled));

        assertThatThrownBy(() -> orderService.cancelOrder(1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("FILLED");
    }

    private Order pendingOrder(Long id, OrderSide side, int qty) {
        Order o = new Order("T001", "AAPL", "TECH", qty, side);
        o.setStatus(OrderStatus.PENDING);
        try {
            var field = Order.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(o, id);
        } catch (Exception ignored) {}
        return o;
    }

    private PortfolioPosition position(String traderId, String stock, int qty) {
        return new PortfolioPosition(traderId, stock, "TECH", qty);
    }
}

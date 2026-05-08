package com.trading.api.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "portfolio_positions",
        uniqueConstraints = @UniqueConstraint(columnNames = {"trader_id", "stock"}))
@Getter
@Setter
@NoArgsConstructor
public class PortfolioPosition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "trader_id", nullable = false)
    private String traderId;

    @Column(nullable = false)
    private String stock;

    @Column(nullable = false)
    private String sector;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public PortfolioPosition(String traderId, String stock, String sector, int quantity) {
        this.traderId = traderId;
        this.stock    = stock;
        this.sector   = sector;
        this.quantity = quantity;
    }
}

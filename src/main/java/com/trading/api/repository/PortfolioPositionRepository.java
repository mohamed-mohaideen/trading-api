package com.trading.api.repository;

import com.trading.api.model.PortfolioPosition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface PortfolioPositionRepository extends JpaRepository<PortfolioPosition, Long> {

    List<PortfolioPosition> findAllByTraderId(String traderId);

    Optional<PortfolioPosition> findByTraderIdAndStock(String traderId, String stock);

    /**
     * Pessimistic write lock — used when adjusting share quantities atomically.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PortfolioPosition p WHERE p.traderId = :traderId AND p.stock = :stock")
    Optional<PortfolioPosition> findByTraderIdAndStockWithLock(
            @Param("traderId") String traderId,
            @Param("stock")    String stock);
}

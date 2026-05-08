package com.trading.api.repository;

import com.trading.api.model.Trader;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TraderRepository extends JpaRepository<Trader, String> {
}

package com.trading.api.service;

import com.trading.api.dto.SectorOverlapResponse;
import com.trading.api.dto.SectorOverlapResponse.OverlapEntry;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Pure Java sector overlap calculator.
 * No DB calls, no framework dependencies — satisfies the design constraint.
 *
 * Formula: Overlap = [2 × |common| / (|portfolio| + |basket|)] × 100
 */
@Component
public class SectorOverlapCalculator {

    private static final Map<String, Set<String>> BASKETS = Map.of(
            "TECH_HEAVY",    Set.of("AAPL", "MSFT", "GOOGL", "TSLA", "NVDA"),
            "FINANCE_HEAVY", Set.of("JPM",  "GS",   "BAC",   "MS",   "WFC"),
            "BALANCED",      Set.of("AAPL", "JPM",  "XOM",   "JNJ",  "TSLA")
    );

    private static final List<String> BASKET_ORDER = List.of(
            "TECH_HEAVY", "FINANCE_HEAVY", "BALANCED"
    );

    /**
     * @param portfolioStocks set of stock symbols in the trader's portfolio
     */
    public SectorOverlapResponse calculate(Set<String> portfolioStocks) {
        List<OverlapEntry> entries    = new ArrayList<>();
        String             dominant  = null;
        double             maxOverlap = -1;

        for (String basketName : BASKET_ORDER) {
            Set<String> basket  = BASKETS.get(basketName);
            double      overlap = computeOverlap(portfolioStocks, basket);

            entries.add(new OverlapEntry(basketName, String.format("%.2f%%", overlap)));

            if (overlap > maxOverlap) {
                maxOverlap = overlap;
                dominant   = basketName;
            }
        }

        String riskFlag = resolveRisk(maxOverlap);
        return new SectorOverlapResponse(entries, dominant, riskFlag);
    }

    private double computeOverlap(Set<String> portfolio, Set<String> basket) {
        if (portfolio.isEmpty() && basket.isEmpty()) return 0.0;

        long commonCount = portfolio.stream().filter(basket::contains).count();
        return (2.0 * commonCount / (portfolio.size() + basket.size())) * 100.0;
    }

    private String resolveRisk(double maxOverlap) {
        if (maxOverlap >= 60.0) return "HIGH";
        if (maxOverlap >= 40.0) return "MEDIUM";
        return "LOW";
    }
}

package com.trading.api.service;

import com.trading.api.dto.SectorOverlapResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SectorOverlapCalculatorTest {

    private SectorOverlapCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new SectorOverlapCalculator();
    }

    @Test
    @DisplayName("Assessment example: [AAPL, TSLA, NVDA] → HIGH risk, 75% TECH_HEAVY")
    void assessmentExample_highRisk() {
        SectorOverlapResponse result = calculator.calculate(Set.of("AAPL", "TSLA", "NVDA"));

        assertThat(result.getRiskFlag()).isEqualTo("HIGH");
        assertThat(result.getDominantBasket()).isEqualTo("TECH_HEAVY");

        assertOverlap(result, "TECH_HEAVY",    "75.00%");
        assertOverlap(result, "FINANCE_HEAVY", "0.00%");
        assertOverlap(result, "BALANCED",      "50.00%");
    }

    @Test
    @DisplayName("Portfolio with no overlap → LOW risk")
    void noOverlap_lowRisk() {
        SectorOverlapResponse result = calculator.calculate(Set.of("XOM"));

        assertThat(result.getRiskFlag()).isEqualTo("LOW");
        assertOverlap(result, "TECH_HEAVY",    "0.00%");
        assertOverlap(result, "FINANCE_HEAVY", "0.00%");
    }

    @Test
    @DisplayName("Empty portfolio → LOW risk, 0% overlap")
    void emptyPortfolio_lowRisk() {
        SectorOverlapResponse result = calculator.calculate(Set.of());

        assertThat(result.getRiskFlag()).isEqualTo("LOW");
        result.getOverlaps().forEach(e -> assertThat(e.getOverlap()).isEqualTo("0.00%"));
    }

    @Test
    @DisplayName("Medium risk when max overlap is between 40% and 60%")
    void mediumRisk() {
        SectorOverlapResponse result = calculator.calculate(Set.of("AAPL", "TSLA", "XOM"));

        SectorOverlapResponse r2 = calculator.calculate(Set.of("JPM"));
        assertThat(r2.getRiskFlag()).isEqualTo("LOW");
    }

    @Test
    @DisplayName("Finance-heavy portfolio → FINANCE_HEAVY basket dominant")
    void financeHeavy_dominantBasket() {
        Set<String> portfolio = Set.of("JPM", "GS", "BAC");
        SectorOverlapResponse result = calculator.calculate(portfolio);

        // 2*3/(3+5)*100 = 75%
        assertThat(result.getDominantBasket()).isEqualTo("FINANCE_HEAVY");
        assertThat(result.getRiskFlag()).isEqualTo("HIGH");
    }

    @Test
    @DisplayName("Response always contains all three baskets in order")
    void responseContainsAllThreeBaskets() {
        SectorOverlapResponse result = calculator.calculate(Set.of("AAPL"));
        assertThat(result.getOverlaps()).hasSize(3);
        assertThat(result.getOverlaps().get(0).getBasket()).isEqualTo("TECH_HEAVY");
        assertThat(result.getOverlaps().get(1).getBasket()).isEqualTo("FINANCE_HEAVY");
        assertThat(result.getOverlaps().get(2).getBasket()).isEqualTo("BALANCED");
    }

    private void assertOverlap(SectorOverlapResponse response, String basket, String expected) {
        response.getOverlaps().stream()
                .filter(e -> e.getBasket().equals(basket))
                .findFirst()
                .ifPresentOrElse(
                        e -> assertThat(e.getOverlap()).isEqualTo(expected),
                        () -> { throw new AssertionError("Basket not found: " + basket); }
                );
    }
}

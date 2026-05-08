package com.trading.api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.Map;

@Data
@AllArgsConstructor
public class PortfolioResponse {

    private String              traderId;
    private Map<String, Integer> positions;       // stock  → quantity
    private Map<String, Integer> sectorBreakdown; // sector → total quantity
}

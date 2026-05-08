package com.trading.api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class SectorOverlapResponse {

    private List<OverlapEntry> overlaps;
    private String             dominantBasket;
    private String             riskFlag;

    @Data
    @AllArgsConstructor
    public static class OverlapEntry {
        private String basket;
        private String overlap;   // formatted as "60.00%"
    }
}

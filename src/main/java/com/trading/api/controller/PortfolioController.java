package com.trading.api.controller;

import com.trading.api.dto.AddToPortfolioRequest;
import com.trading.api.dto.PortfolioResponse;
import com.trading.api.dto.SectorOverlapResponse;
import com.trading.api.service.PortfolioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/traders/{traderId}")
@RequiredArgsConstructor
public class PortfolioController {

    private final PortfolioService portfolioService;

    @GetMapping("/portfolio")
    public PortfolioResponse getPortfolio(@PathVariable String traderId) {
        return portfolioService.getPortfolio(traderId);
    }

    @PostMapping("/portfolio")
    @ResponseStatus(HttpStatus.CREATED)
    public PortfolioResponse addToPortfolio(
            @PathVariable String traderId,
            @RequestBody @Valid AddToPortfolioRequest request) {
        return portfolioService.addToPortfolio(traderId, request);
    }

    @GetMapping("/portfolio/overlap")
    public SectorOverlapResponse getSectorOverlap(@PathVariable String traderId) {
        return portfolioService.getSectorOverlap(traderId);
    }
}

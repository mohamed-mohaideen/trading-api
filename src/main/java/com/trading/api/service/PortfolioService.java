package com.trading.api.service;

import com.trading.api.dto.AddToPortfolioRequest;
import com.trading.api.dto.PortfolioResponse;
import com.trading.api.dto.SectorOverlapResponse;
import com.trading.api.exception.ResourceNotFoundException;
import com.trading.api.model.PortfolioPosition;
import com.trading.api.model.Trader;
import com.trading.api.repository.PortfolioPositionRepository;
import com.trading.api.repository.TraderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PortfolioService {

    private final PortfolioPositionRepository positionRepository;
    private final TraderRepository            traderRepository;
    private final SectorOverlapCalculator     overlapCalculator;

    @Transactional(readOnly = true)
    public PortfolioResponse getPortfolio(String traderId) {
        requireTrader(traderId);
        List<PortfolioPosition> positions = positionRepository.findAllByTraderId(traderId);
        return buildResponse(traderId, positions);
    }

    @Transactional
    public PortfolioResponse addToPortfolio(String traderId, AddToPortfolioRequest req) {
        ensureTraderExists(traderId);

        PortfolioPosition pos = positionRepository
                .findByTraderIdAndStockWithLock(traderId, req.getStock())
                .orElse(new PortfolioPosition(traderId, req.getStock(), req.getSector(), 0));

        pos.setQuantity(pos.getQuantity() + req.getQuantity());
        positionRepository.save(pos);

        List<PortfolioPosition> all = positionRepository.findAllByTraderId(traderId);
        return buildResponse(traderId, all);
    }

    @Transactional(readOnly = true)
    public SectorOverlapResponse getSectorOverlap(String traderId) {
        requireTrader(traderId);
        Set<String> stocks = positionRepository.findAllByTraderId(traderId)
                .stream()
                .filter(p -> p.getQuantity() > 0)
                .map(PortfolioPosition::getStock)
                .collect(Collectors.toSet());
        return overlapCalculator.calculate(stocks);
    }

    private void requireTrader(String traderId) {
        if (!traderRepository.existsById(traderId)) {
            throw new ResourceNotFoundException("Trader not found: " + traderId);
        }
    }

    private void ensureTraderExists(String traderId) {
        if (!traderRepository.existsById(traderId)) {
            traderRepository.save(new Trader(traderId));
        }
    }

    private PortfolioResponse buildResponse(String traderId, List<PortfolioPosition> positions) {
        Map<String, Integer> posMap = positions.stream()
                .collect(Collectors.toMap(PortfolioPosition::getStock, PortfolioPosition::getQuantity));

        Map<String, Integer> sectorMap = positions.stream()
                .collect(Collectors.groupingBy(
                        PortfolioPosition::getSector,
                        Collectors.summingInt(PortfolioPosition::getQuantity)));

        return new PortfolioResponse(traderId, posMap, sectorMap);
    }
}

package com.optimism.backtest.domain.service;

import com.optimism.backtest.domain.model.CustomPortfolio;
import com.optimism.backtest.domain.model.PortfolioAsset;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.util.List;

@ApplicationScoped
public class PortfolioService {

    @Transactional
    public CustomPortfolio createOrUpdate(Long userId, String name, List<PortfolioAsset> assets) {
        validateWeights(assets);
        CustomPortfolio portfolio = new CustomPortfolio();
        portfolio.userId = userId;
        portfolio.name = name;
        portfolio.assets = assets;
        portfolio.persist();
        return portfolio;
    }

    private void validateWeights(List<PortfolioAsset> assets) {
        BigDecimal sum = assets.stream()
                .map(a -> a.weight)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (sum.compareTo(BigDecimal.ONE) != 0) {
            throw new IllegalArgumentException("Portfolio weights must sum to 1.0 (100%)");
        }
    }

    public CustomPortfolio find(Long id) {
        return CustomPortfolio.findById(id);
    }

    public List<CustomPortfolio> listByUser(Long userId) {
        return CustomPortfolio.list("userId", userId);
    }
}

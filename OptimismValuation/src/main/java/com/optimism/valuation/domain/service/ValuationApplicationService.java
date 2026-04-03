package com.optimism.valuation.domain.service;

import com.optimism.valuation.domain.model.ValuationData;
import com.optimism.valuation.domain.model.ValuationDerivedMetrics;
import com.optimism.valuation.domain.port.SovereignBondYieldProvider;
import com.optimism.yahoo.domain.model.CompanyFinancialData;
import com.optimism.yahoo.domain.port.CompanyFinancialProvider;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.math.BigDecimal;

@ApplicationScoped
public class ValuationApplicationService {

    @Inject
    CompanyFinancialProvider yahooProvider;

    @Inject
    SovereignBondYieldProvider bondYieldProvider;

    @Inject
    ValuationCalculator valuationCalculator;

    @Inject
    ScoringService scoringService;

    public ValuationData evaluate(String symbol) {

        ValuationData vD = null;
        try {
            // 1. Fetch raw financial data
            CompanyFinancialData financials = yahooProvider.retrieve(symbol);

            // 2. Fetch risk-free rate
            BigDecimal riskFreeRate = bondYieldProvider.get10YearYield(financials.country());

            // 3. Calculate derived metrics
            ValuationDerivedMetrics derivedMetrics = valuationCalculator.calculateDerivedMetrics(financials, riskFreeRate);

            // 4. Apply scoring and get final GuruStockData
            vD = scoringService.scoreStock(financials, derivedMetrics);
        } catch (RuntimeException e) {
            System.out.println(e.getMessage());
            vD = new ValuationData();
            vD.stockName = symbol;
            vD.status = "Error: " + e.getMessage();
        }
        return vD;
    }
}

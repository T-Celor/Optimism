package com.optimism.yahoo.domain.model;

import java.math.BigDecimal;

public record CompanyFinancialData(

        String symbol,
        String shortName,
        String country,

        BigDecimal ebit,
        BigDecimal ebitda,
        BigDecimal grossProfit,
        BigDecimal operatingMargin,
        BigDecimal taxRate,

        BigDecimal equity,
        BigDecimal debt,
        BigDecimal cash,

        BigDecimal marketCap,
        BigDecimal enterpriseValue,
        BigDecimal freeCashflow,

        BigDecimal stock52WeekChange, // Added for Momentum Score
        BigDecimal earningsGrowth,   // Added for Momentum Score
        BigDecimal revenueGrowth,    // Added for Momentum Score
        String recommendationKey,    // Added for Momentum Score
        BigDecimal currentRatio,     // Added for Financial Strength Score

        BigDecimal beta,
        BigDecimal interestExpense,
        BigDecimal netIncome,
        BigDecimal price,
        BigDecimal totalRevenue,
        BigDecimal bookValue,
        BigDecimal sharesOutstanding,
        BigDecimal peTtm,
        String sector,
        String industry
) {
}

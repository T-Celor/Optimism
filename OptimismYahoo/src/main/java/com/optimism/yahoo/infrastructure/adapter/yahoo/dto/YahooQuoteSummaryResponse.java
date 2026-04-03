package com.optimism.yahoo.infrastructure.adapter.yahoo.dto;

import java.util.List;

public record YahooQuoteSummaryResponse(
        QuoteSummary quoteSummary
) {

    public record QuoteSummary(
            List<Result> result
    ) {}

    public record Result(
            SummaryProfile summaryProfile,
            FinancialData financialData,
            DefaultKeyStatistics defaultKeyStatistics,
            Price price,
            IncomeStatementHistory incomeStatementHistory,
            BalanceSheetHistory balanceSheetHistory,
            RecommendationTrend recommendationTrend // Added recommendationTrend
    ) {}

    public record SummaryProfile(
            String country,
            String sector, // Added sector
            String industry // Added industry
    ) {}

    public record FinancialData(
            RawValue totalCash,
            RawValue totalDebt,
            RawValue totalRevenue,
            RawValue ebitda,
            RawValue enterpriseValue,
            RawValue freeCashflow,
            RawValue earningsGrowth, // Added earningsGrowth
            RawValue revenueGrowth, // Added revenueGrowth
            RawValue currentRatio // Added currentRatio
    ) {}

    public record DefaultKeyStatistics(
            RawValue beta,
            RawValue bookValue,
            RawValue sharesOutstanding,
            RawValue trailingEps
    ) {}

    public record Price(
            String shortName,
            RawValue marketCap,
            RawValue regularMarketPrice,
            RawValue fiftyTwoWeekChange // Added fiftyTwoWeekChange for stock price momentum
    ) {}

    public record IncomeStatementHistory(
            List<IncomeStatement> incomeStatementHistory
    ) {}

    public record IncomeStatement(
            RawValue grossProfit,
            RawValue ebit,
            RawValue incomeTaxExpense,
            RawValue incomeBeforeTax,
            RawValue interestExpense,
            RawValue netIncome
    ) {}

    public record BalanceSheetHistory(
            List<BalanceSheet> balanceSheetStatements
    ) {}

    public record BalanceSheet(
            RawValue totalStockholderEquity,
            RawValue cash
    ) {}

    public record RecommendationTrend(
            List<Recommendation> trend // Assuming a list of recommendations
    ) {}

    public record Recommendation(
            String strongBuy, // Assuming these are counts or similar
            String buy,
            String hold,
            String sell,
            String strongSell,
            String period, // e.g., "0m", "3m"
            String recommendationKey // This is the field we want for the score
    ) {}

    public record RawValue(
            Double raw
    ) {}
}

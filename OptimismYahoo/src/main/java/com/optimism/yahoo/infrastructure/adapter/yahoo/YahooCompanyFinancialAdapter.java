package com.optimism.yahoo.infrastructure.adapter.yahoo;

import com.optimism.yahoo.domain.model.CompanyFinancialData;
import com.optimism.yahoo.domain.port.CompanyFinancialProvider;
import com.optimism.yahoo.infrastructure.adapter.yahoo.dto.YahooQuoteSummaryResponse;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Optional;

@ApplicationScoped
public class YahooCompanyFinancialAdapter
        implements CompanyFinancialProvider {

    @Inject
    @RestClient
    YahooFinanceClient client;

    @Inject
    YahooAuthService authService;

    @Override
    public CompanyFinancialData retrieve(String symbol) {

        String modules =
                "summaryProfile," +
                "financialData," +
                "defaultKeyStatistics," +
                "price," +
                "incomeStatementHistory," +
                "balanceSheetHistory," +
                "recommendationTrend"; // Added recommendationTrend

        YahooQuoteSummaryResponse response =
                client.getQuoteSummary(
                        symbol,
                        modules,
                        authService.getCrumb(),
                        authService.getCookie()
                ).await().indefinitely();

        var result =
                response.quoteSummary()
                        .result()
                        .getFirst();

        var income =
                result.incomeStatementHistory()
                        .incomeStatementHistory()
                        .getFirst();

        var balance =
                result.balanceSheetHistory()
                        .balanceSheetStatements()
                        .getFirst();

        BigDecimal incomeBeforeTax = bd(income.incomeBeforeTax());
        BigDecimal taxRate;

        if (incomeBeforeTax.compareTo(BigDecimal.ZERO) != 0) {
            taxRate = bd(income.incomeTaxExpense())
                        .divide(
                                incomeBeforeTax,
                                MathContext.DECIMAL64
                        );
        } else {
            taxRate = BigDecimal.ZERO;
        }

        BigDecimal ebitFromYahoo = bd(income.ebit()); // Raw EBIT from Yahoo
        BigDecimal ebitda = bd(result.financialData().ebitda());
        BigDecimal grossProfit = bd(income.grossProfit());
        BigDecimal enterpriseValue = bd(result.financialData().enterpriseValue());
        BigDecimal freeCashflow = bd(result.financialData().freeCashflow());
        BigDecimal currentRatio = bd(result.financialData().currentRatio()); // Extract currentRatio

        BigDecimal netIncome = bd(income.netIncome());

        BigDecimal price = bd(result.price().regularMarketPrice());
        BigDecimal totalRevenue = bd(result.financialData().totalRevenue());
        BigDecimal bookValue = bd(result.defaultKeyStatistics().bookValue());
        BigDecimal sharesOutstanding = bd(result.defaultKeyStatistics().sharesOutstanding());
        
        // Calculate peTtm
        BigDecimal peTtm = BigDecimal.ZERO;
        BigDecimal trailingEps = bd(result.defaultKeyStatistics().trailingEps());
        if (trailingEps.compareTo(BigDecimal.ZERO) != 0) {
            peTtm = price.divide(trailingEps, MathContext.DECIMAL64);
        }

        String sector = result.summaryProfile().sector();
        String industry = result.summaryProfile().industry();
        String shortName = result.price().shortName(); // Extract shortName
        String country = result.summaryProfile().country(); // Extract country

        // Calculate operatingMargin = EBIT / Revenue
        BigDecimal operatingMargin = BigDecimal.ZERO;
        if (totalRevenue.compareTo(BigDecimal.ZERO) != 0) {
            operatingMargin = ebitFromYahoo.divide(totalRevenue, MathContext.DECIMAL64);
        }

        // Derive EBIT from Revenue * OperatingMargin
        BigDecimal calculatedEbit = totalRevenue.multiply(operatingMargin, MathContext.DECIMAL64);

        // Extract new momentum fields
        BigDecimal stock52WeekChange = bd(result.price().fiftyTwoWeekChange());
        BigDecimal earningsGrowth = bd(result.financialData().earningsGrowth());
        BigDecimal revenueGrowth = bd(result.financialData().revenueGrowth());
        String recommendationKey = Optional.ofNullable(result.recommendationTrend())
                                            .map(YahooQuoteSummaryResponse.RecommendationTrend::trend)
                                            .filter(list -> !list.isEmpty())
                                            .map(list -> list.getFirst().recommendationKey())
                                            .orElse("none");


        return new CompanyFinancialData(
                symbol,
                shortName, // Corrected: shortName as the second argument
                country,   // Corrected: country as the third argument
                calculatedEbit,
                ebitda,
                grossProfit,
                operatingMargin,
                taxRate,
                bd(balance.totalStockholderEquity()),
                bd(result.financialData().totalDebt()),
                bd(result.financialData().totalCash()),
                bd(result.price().marketCap()),
                enterpriseValue,
                freeCashflow,
                stock52WeekChange,
                earningsGrowth,
                revenueGrowth,
                recommendationKey,
                currentRatio, // Pass currentRatio
                bd(result.defaultKeyStatistics().beta()),
                bd(income.interestExpense()),
                netIncome,
                price,
                totalRevenue,
                bookValue,
                sharesOutstanding,
                peTtm,
                sector,
                industry
        );
    }

    private BigDecimal bd(Double value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(value);
    }

    private BigDecimal bd(YahooQuoteSummaryResponse.RawValue rawValue) {
        if (rawValue == null || rawValue.raw() == null) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(rawValue.raw());
    }
}

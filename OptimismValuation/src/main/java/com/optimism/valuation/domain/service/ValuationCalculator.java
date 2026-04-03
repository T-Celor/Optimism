package com.optimism.valuation.domain.service;

import com.optimism.valuation.domain.model.ValuationDerivedMetrics;
import com.optimism.yahoo.domain.model.CompanyFinancialData;
import jakarta.enterprise.context.ApplicationScoped;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Map;

@ApplicationScoped
public class ValuationCalculator {

    // Constants for CAPM and default debt cost
    private static final BigDecimal ERP = BigDecimal.valueOf(0.05);  // Equity Risk Premium 5%
    private static final BigDecimal DEFAULT_TAX_RATE = BigDecimal.valueOf(0.25); // Default Tax Rate 25%
    private static final int DECIMAL_PLACES = 4;
    private static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_UP;
    private static final MathContext MC = new MathContext(10, RoundingMode.HALF_UP); // Use higher precision for intermediate calculations

    // ROIC Calculation Constants
    private static final BigDecimal EXCESS_CASH_REVENUE_RATIO = BigDecimal.valueOf(0.05); // 5% of revenue for excess cash

    // WACC Beta Clamping Constants
    private static final BigDecimal BETA_MIN = BigDecimal.valueOf(0.6);
    private static final BigDecimal BETA_MAX = BigDecimal.valueOf(2.0);

    // D&A Ratios for EBIT Fallback
    private static final Map<String, BigDecimal> DANDA_RATIOS = Map.of(
            "Technology", BigDecimal.valueOf(0.03),
            "Software", BigDecimal.valueOf(0.03),
            "Semiconductor", BigDecimal.valueOf(0.05),
            "Industrial", BigDecimal.valueOf(0.07),
            "Aerospace & Defense", BigDecimal.valueOf(0.06)
    );
    private static final BigDecimal DANDA_RATIO_GENERIC = BigDecimal.valueOf(0.05);

    // Default Rd (Cost of Debt) Ratios for Fallback
    private static final Map<String, BigDecimal> DEFAULT_RD_SECTOR = Map.of(
            "Technology", BigDecimal.valueOf(0.04), // Large Cap Tech
            "Software", BigDecimal.valueOf(0.04),
            "Semiconductor", BigDecimal.valueOf(0.04),
            "Industrial", BigDecimal.valueOf(0.05),
            "Aerospace & Defense", BigDecimal.valueOf(0.05)
    );
    private static final BigDecimal DEFAULT_RD_HIGH_GROWTH = BigDecimal.valueOf(0.06); // Generic for high growth
    private static final BigDecimal DEFAULT_RD_GENERIC = BigDecimal.valueOf(0.05); // Generic fallback

    public ValuationDerivedMetrics calculateDerivedMetrics(
            CompanyFinancialData financials,
            BigDecimal riskFreeRate // This is Rf
    ) {
        // Extract required data
        BigDecimal marketCap = financials.marketCap();
        BigDecimal totalDebt = financials.debt();
        BigDecimal cash = financials.cash();
        BigDecimal beta = financials.beta();
        BigDecimal interestExpense = financials.interestExpense();
        BigDecimal ebitda = financials.ebitda();
        BigDecimal taxRate = financials.taxRate();
        BigDecimal totalRevenue = financials.totalRevenue();
        BigDecimal ebitFromFinancials = financials.ebit(); // Raw EBIT from financials

        BigDecimal equity = financials.bookValue().multiply(financials.sharesOutstanding(), MC);

        // Ensure taxRate is not null or zero for calculation, use default if needed
        if (taxRate == null || taxRate.compareTo(BigDecimal.ZERO) == 0) {
            taxRate = DEFAULT_TAX_RATE;
        }

        // 1. Capital Invested Calculation (Improved)
        BigDecimal excessCashThreshold = totalRevenue.multiply(EXCESS_CASH_REVENUE_RATIO, MC);
        BigDecimal excessCash = cash.subtract(excessCashThreshold).max(BigDecimal.ZERO); // max(cash - 0.05 * revenue, 0)
        BigDecimal capitalInvested = equity.add(totalDebt).subtract(excessCash);

        // 2. NOPAT Calculation (EBIT with D&A Fallback)
        BigDecimal ebit;
        if (ebitFromFinancials == null || ebitFromFinancials.compareTo(BigDecimal.ZERO) == 0) {
            // EBIT missing or zero, use EBITDA - estimatedDandA
            BigDecimal estimatedDandARatio = getEstimatedDandARatio(financials.sector(), financials.industry());
            BigDecimal estimatedDandA = totalRevenue.multiply(estimatedDandARatio, MC);
            ebit = ebitda.subtract(estimatedDandA);
        } else {
            ebit = ebitFromFinancials;
        }
        BigDecimal nopat = ebit.multiply(BigDecimal.ONE.subtract(taxRate), MC);

        // ROIC = NOPAT / Capital invested
        BigDecimal roic = BigDecimal.ZERO;
        if (capitalInvested.compareTo(BigDecimal.ZERO) != 0) {
            roic = nopat.divide(capitalInvested, MC);
        }

        // 3. WACC Calculation (Improved)
        BigDecimal E = marketCap;
        BigDecimal D = totalDebt;
        BigDecimal V = E.add(D);

        BigDecimal wE = BigDecimal.ZERO;
        BigDecimal wD = BigDecimal.ZERO;
        if (V.compareTo(BigDecimal.ZERO) != 0) {
            wE = E.divide(V, MC);
            wD = D.divide(V, MC);
        }

        // Cost of Equity
        BigDecimal clampedBeta = clamp(beta, BETA_MIN, BETA_MAX);
        BigDecimal Re = riskFreeRate.add(clampedBeta.multiply(ERP, MC));

        // Cost of Debt
        BigDecimal Rd;
        if (interestExpense == null || interestExpense.compareTo(BigDecimal.ZERO) == 0
                || totalDebt.compareTo(BigDecimal.ZERO) == 0) {
            Rd = getDefaultRd(financials.sector(), financials.industry());
        } else {
            Rd = interestExpense.divide(totalDebt, MC);
        }

        BigDecimal Rd_after = Rd.multiply(BigDecimal.ONE.subtract(DEFAULT_TAX_RATE), MC);

        // WACC
        BigDecimal wacc = wE.multiply(Re, MC)
                .add(wD.multiply(Rd_after, MC));

        // EVA = NOPAT - (Capital Invested * WACC)
        BigDecimal eva = nopat.subtract(capitalInvested.multiply(wacc, MC));

        // EVA Yield = EVA / Capital Invested
        BigDecimal evaYield = BigDecimal.ZERO;
        if (capitalInvested.compareTo(BigDecimal.ZERO) != 0) {
            evaYield = eva.divide(capitalInvested, MC);
        }

        // Apply final rounding to 4 decimal places for the returned metrics
        return new ValuationDerivedMetrics(
                capitalInvested.setScale(DECIMAL_PLACES, ROUNDING_MODE),
                nopat.setScale(DECIMAL_PLACES, ROUNDING_MODE),
                roic.setScale(DECIMAL_PLACES, ROUNDING_MODE),
                wacc.setScale(DECIMAL_PLACES, ROUNDING_MODE),
                evaYield.setScale(DECIMAL_PLACES, ROUNDING_MODE)
        );
    }

    // Helper method to get estimated D&A ratio based on sector/industry
    private BigDecimal getEstimatedDandARatio(String sector, String industry) {
        // Prioritize specific industry, then broader sector, then generic
        if (DANDA_RATIOS.containsKey(industry)) {
            return DANDA_RATIOS.get(industry);
        }
        if (DANDA_RATIOS.containsKey(sector)) {
            return DANDA_RATIOS.get(sector);
        }
        return DANDA_RATIO_GENERIC;
    }

    // Helper method to get default Rd based on sector/industry
    private BigDecimal getDefaultRd(String sector, String industry) {
        // Prioritize specific industry, then broader sector, then generic
        if (DEFAULT_RD_SECTOR.containsKey(industry)) {
            return DEFAULT_RD_SECTOR.get(industry);
        }
        if (DEFAULT_RD_SECTOR.containsKey(sector)) {
            return DEFAULT_RD_SECTOR.get(sector);
        }
        // Fallback for high growth if applicable, otherwise generic
        // This logic can be refined further based on more specific company characteristics
        return DEFAULT_RD_GENERIC;
    }

    // Helper method to clamp a BigDecimal value within a min and max
    private BigDecimal clamp(BigDecimal value, BigDecimal min, BigDecimal max) {
        return value.max(min).min(max);
    }
}

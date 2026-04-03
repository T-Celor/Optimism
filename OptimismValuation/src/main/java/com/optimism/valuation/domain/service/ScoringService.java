package com.optimism.valuation.domain.service;

import com.optimism.valuation.domain.model.ValuationData;
import com.optimism.valuation.domain.model.ValuationDerivedMetrics;
import com.optimism.yahoo.domain.model.CompanyFinancialData;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

@ApplicationScoped
public class ScoringService {

    private static final Logger LOG = Logger.getLogger(ScoringService.class);

    private static final int DECIMAL_PLACES = 4;
    private static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_UP;
    private static final MathContext MC = new MathContext(10, RoundingMode.HALF_UP);

    // =========================================================
    // SCORE WEIGHTS
    // =========================================================

    private static final BigDecimal QUALITY_ROIC_SPREAD_WEIGHT = BigDecimal.valueOf(0.40);
    private static final BigDecimal QUALITY_OPERATING_MARGIN_WEIGHT = BigDecimal.valueOf(0.25);
    private static final BigDecimal QUALITY_FCF_MARGIN_WEIGHT = BigDecimal.valueOf(0.20);
    private static final BigDecimal QUALITY_REVENUE_GROWTH_WEIGHT = BigDecimal.valueOf(0.15);

    private static final BigDecimal VALUE_PE_WEIGHT = BigDecimal.valueOf(0.35);
    private static final BigDecimal VALUE_EVEBITDA_WEIGHT = BigDecimal.valueOf(0.25);
    private static final BigDecimal VALUE_EVAYIELD_WEIGHT = BigDecimal.valueOf(0.25);
    private static final BigDecimal VALUE_FCFYIELD_WEIGHT = BigDecimal.valueOf(0.15);

    private static final BigDecimal GROWTH_REVENUE_WEIGHT = BigDecimal.valueOf(0.50);
    private static final BigDecimal GROWTH_EARNINGS_WEIGHT = BigDecimal.valueOf(0.50);

    private static final BigDecimal MOMENTUM_PRICE_WEIGHT = BigDecimal.valueOf(0.5);
    private static final BigDecimal MOMENTUM_EARNINGS_WEIGHT = BigDecimal.valueOf(0.2);
    private static final BigDecimal MOMENTUM_REVENUE_WEIGHT = BigDecimal.valueOf(0.2);
    private static final BigDecimal MOMENTUM_ANALYST_WEIGHT = BigDecimal.valueOf(0.1);

    private static final BigDecimal MOAT_GROSS_MARGIN_WEIGHT = BigDecimal.valueOf(0.30);
    private static final BigDecimal MOAT_OPERATING_MARGIN_WEIGHT = BigDecimal.valueOf(0.30);
    private static final BigDecimal MOAT_ROIC_CONSISTENCY_WEIGHT = BigDecimal.valueOf(0.25);
    private static final BigDecimal MOAT_LOW_BETA_STABILITY_WEIGHT = BigDecimal.valueOf(0.15);

    private static final BigDecimal FS_DEBT_EQUITY_WEIGHT = BigDecimal.valueOf(0.40);
    private static final BigDecimal FS_CURRENT_RATIO_WEIGHT = BigDecimal.valueOf(0.30);
    private static final BigDecimal FS_CASH_DEBT_WEIGHT = BigDecimal.valueOf(0.30);

    private static final BigDecimal PROFITABILITY_SPREAD_WEIGHT = BigDecimal.valueOf(0.70);
    private static final BigDecimal PROFITABILITY_ROIC_LEVEL_WEIGHT = BigDecimal.valueOf(0.30);

    // =========================================================
    // FINAL SCORE WEIGHTS
    // =========================================================

    private static final BigDecimal FINAL_QUALITY_WEIGHT = BigDecimal.valueOf(0.22);
    private static final BigDecimal FINAL_VALUE_WEIGHT = BigDecimal.valueOf(0.18);
    private static final BigDecimal FINAL_GROWTH_WEIGHT = BigDecimal.valueOf(0.18);
    private static final BigDecimal FINAL_PROFITABILITY_WEIGHT = BigDecimal.valueOf(0.15);
    private static final BigDecimal FINAL_MOMENTUM_WEIGHT = BigDecimal.valueOf(0.10);
    private static final BigDecimal FINAL_FINANCIAL_STRENGTH_WEIGHT = BigDecimal.valueOf(0.10);
    private static final BigDecimal FINAL_MOAT_WEIGHT = BigDecimal.valueOf(0.07);

    // =========================================================
    // MAIN
    // =========================================================

    public ValuationData scoreStock(
            CompanyFinancialData financials,
            ValuationDerivedMetrics derivedMetrics
    ) {

        ValuationData valuationData = new ValuationData();

        valuationData.symbol = financials.symbol();
        valuationData.stockName = financials.shortName() != null
                ? financials.shortName()
                : financials.symbol();
        valuationData.freeCashFlow = safe(financials.freeCashflow());

        // =====================================================
        // INPUTS
        // =====================================================

        valuationData.inputs.sector = financials.sector();
        valuationData.inputs.subSector = financials.industry();
        valuationData.inputs.price = financials.price();
        valuationData.inputs.marketCap = financials.marketCap();
        valuationData.inputs.totalDebt = financials.debt();
        valuationData.inputs.cash = financials.cash();
        valuationData.inputs.ebitda = financials.ebitda();
        valuationData.inputs.netIncome = financials.netIncome();
        valuationData.inputs.totalRevenue = financials.totalRevenue();
        valuationData.inputs.bookValue = financials.bookValue();
        valuationData.inputs.sharesOutstanding = financials.sharesOutstanding();
        valuationData.inputs.beta = financials.beta();
        valuationData.inputs.taxRate = financials.taxRate();
        valuationData.inputs.interestExpense = financials.interestExpense();
        valuationData.inputs.peTtm = financials.peTtm();

        // =====================================================
        // DERIVED METRICS
        // =====================================================

        valuationData.derivedMetrics.capitalInvested = derivedMetrics.capitalInvested();
        valuationData.derivedMetrics.nopat = derivedMetrics.nopat();
        valuationData.derivedMetrics.roic = derivedMetrics.roic();
        valuationData.derivedMetrics.wacc = derivedMetrics.wacc();
        valuationData.derivedMetrics.evaYield = derivedMetrics.evaYield();

        // =====================================================
        // LOCAL VARIABLES
        // =====================================================

        BigDecimal roic = safe(derivedMetrics.roic());
        BigDecimal wacc = safe(derivedMetrics.wacc());
        BigDecimal evaYield = safe(derivedMetrics.evaYield());

        BigDecimal beta = safe(financials.beta());
        BigDecimal peTtm = safe(financials.peTtm());

        BigDecimal totalDebt = safe(financials.debt());
        BigDecimal cash = safe(financials.cash());

        BigDecimal totalRevenue = safe(financials.totalRevenue());
        BigDecimal grossProfit = safe(financials.grossProfit());

        BigDecimal marketCap = safe(financials.marketCap());
        BigDecimal enterpriseValue = safe(financials.enterpriseValue());

        BigDecimal freeCashflow = safe(financials.freeCashflow());

        BigDecimal stock52WeekChange = safe(financials.stock52WeekChange());
        BigDecimal earningsGrowth = safe(financials.earningsGrowth());
        BigDecimal revenueGrowth = safe(financials.revenueGrowth());

        BigDecimal operatingMargin = safe(financials.operatingMargin());
        BigDecimal currentRatio = safe(financials.currentRatio());

        BigDecimal sharesOutstanding = safe(financials.sharesOutstanding());

        BigDecimal totalStockholderEquity =
                safe(financials.bookValue())
                        .multiply(sharesOutstanding, MC);

        String recommendationKey =
                financials.recommendationKey() == null
                        ? "hold"
                        : financials.recommendationKey();

        // =====================================================
        // SCORES
        // =====================================================

        valuationData.scores.qualityScore =
                calculateQualityScore(
                        roic,
                        wacc,
                        operatingMargin,
                        freeCashflow,
                        totalRevenue,
                        revenueGrowth
                );

        valuationData.scores.valueScore =
                calculateValueScore(
                        peTtm,
                        enterpriseValue,
                        financials.ebitda(),
                        evaYield,
                        freeCashflow,
                        marketCap
                );

        valuationData.scores.momentumScore =
                calculateMomentumScore(
                        stock52WeekChange,
                        earningsGrowth,
                        revenueGrowth,
                        recommendationKey
                );

        valuationData.scores.profitabilityScore =
                calculateProfitabilityScore(roic, wacc);

        valuationData.scores.financialStrengthScore =
                calculateFinancialStrengthScore(
                        totalDebt,
                        totalStockholderEquity,
                        cash,
                        currentRatio
                );

        valuationData.scores.growthScore =
                calculateGrowthScore(revenueGrowth, earningsGrowth);

        valuationData.scores.moatScore =
                calculateMoatScore(
                        grossProfit,
                        operatingMargin,
                        roic,
                        beta,
                        totalRevenue
                );


        valuationData.scores.finalScore =
                calculateFinalScore(
                        valuationData.scores.qualityScore,
                        valuationData.scores.valueScore,
                        valuationData.scores.momentumScore,
                        valuationData.scores.profitabilityScore,
                        valuationData.scores.financialStrengthScore,
                        valuationData.scores.growthScore,
                        valuationData.scores.moatScore
                );

        // =====================================================
        // STATUS
        // =====================================================

        valuationData.status =
                classifyStatus(
                        roic,
                        wacc,
                        valuationData.scores.qualityScore,
                        valuationData.scores.valueScore,
                        valuationData.scores.growthScore
                );

        // =====================================================
        // INTRINSIC VALUE
        // =====================================================

        valuationData.calculatedPrice =
                calculateHybridIntrinsicPrice(
                        financials,
                        derivedMetrics,
                        valuationData
                );

        return valuationData;
    }

    // =========================================================
    // HYBRID INTRINSIC VALUE (IMPROVED)
    // =========================================================

    private BigDecimal calculateHybridIntrinsicPrice(
            CompanyFinancialData financials,
            ValuationDerivedMetrics derivedMetrics,
            ValuationData valuationData
    ) {

        BigDecimal shares = safe(financials.sharesOutstanding());
        if (shares.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }

        BigDecimal currentPrice = safe(financials.price());
        BigDecimal marketCap = safe(financials.marketCap());
        BigDecimal revenue = safe(financials.totalRevenue());
        BigDecimal netIncome = safe(financials.netIncome());
        BigDecimal fcf = safe(financials.freeCashflow());
        BigDecimal cash = safe(financials.cash());
        BigDecimal debt = safe(financials.debt());
        BigDecimal ebitda = safe(financials.ebitda());
        BigDecimal bookValue = safe(financials.bookValue()).multiply(shares, MC);

        BigDecimal roic = safe(derivedMetrics.roic());
        BigDecimal wacc = safe(derivedMetrics.wacc());
        BigDecimal evaYield = safe(derivedMetrics.evaYield());

        BigDecimal growthScore = safe(valuationData.scores.growthScore);
        BigDecimal qualityScore = safe(valuationData.scores.qualityScore);
        BigDecimal profitabilityScore = safe(valuationData.scores.profitabilityScore);
        BigDecimal moatScore = safe(valuationData.scores.moatScore);
        BigDecimal valueScore = safe(valuationData.scores.valueScore);


        // =====================================================
        // METHOD 1: EARNINGS-BASED VALUATION (P/E APPROACH)
        // =====================================================

        BigDecimal earningsValue = BigDecimal.ZERO;

        if (netIncome.compareTo(BigDecimal.ZERO) > 0) {
            // Base P/E ratio depends on growth and quality
            BigDecimal baseMultiple = BigDecimal.valueOf(12);

            // Adjust for growth (0-30 range)
            BigDecimal growthAdjustment = growthScore.multiply(BigDecimal.valueOf(2.0), MC);

            // Adjust for quality (0-12 range)
            BigDecimal qualityAdjustment = qualityScore.multiply(BigDecimal.valueOf(0.8), MC);

            // Adjust for profitability (0-10 range)
            BigDecimal profitabilityAdjustment = profitabilityScore.multiply(BigDecimal.valueOf(0.6), MC);

            // ROIC spread adjustment
            BigDecimal roicSpread = roic.subtract(wacc);
            BigDecimal roicAdjustment = roicSpread.multiply(BigDecimal.valueOf(20), MC);

            BigDecimal peMultiple = baseMultiple
                    .add(growthAdjustment)
                    .add(qualityAdjustment)
                    .add(profitabilityAdjustment)
                    .add(roicAdjustment);

            // Clamp P/E between 5 and 45
            peMultiple = clamp(peMultiple, BigDecimal.valueOf(5), BigDecimal.valueOf(45));

            earningsValue = netIncome.multiply(peMultiple, MC);
        }

        // =====================================================
        // METHOD 2: FCF-BASED VALUATION
        // =====================================================

        BigDecimal fcfValue = BigDecimal.ZERO;
        BigDecimal normalizedFcf = fcf;

        // If FCF is negative or zero, estimate from net income
        if (normalizedFcf.compareTo(BigDecimal.ZERO) <= 0 && netIncome.compareTo(BigDecimal.ZERO) > 0) {
            normalizedFcf = netIncome.multiply(BigDecimal.valueOf(0.7), MC);
        } else if (normalizedFcf.compareTo(BigDecimal.ZERO) <= 0) {
            normalizedFcf = ebitda.multiply(BigDecimal.valueOf(0.5), MC);
        }

        if (normalizedFcf.compareTo(BigDecimal.ZERO) > 0) {
            // FCF multiple based on quality and growth
            BigDecimal fcfMultiple = BigDecimal.valueOf(10);

            fcfMultiple = fcfMultiple.add(growthScore.multiply(BigDecimal.valueOf(1.5), MC));
            fcfMultiple = fcfMultiple.add(qualityScore.multiply(BigDecimal.valueOf(0.8), MC));
            fcfMultiple = fcfMultiple.add(moatScore.multiply(BigDecimal.valueOf(0.6), MC));

            // Clamp FCF multiple
            fcfMultiple = clamp(fcfMultiple, BigDecimal.valueOf(6), BigDecimal.valueOf(35));

            fcfValue = normalizedFcf.multiply(fcfMultiple, MC);
        }

        // =====================================================
        // METHOD 3: BOOK VALUE BASED (for value situations)
        // =====================================================

        BigDecimal bookValueEstimate = BigDecimal.ZERO;

        if (bookValue.compareTo(BigDecimal.ZERO) > 0) {
            // Price-to-Book based on profitability
            BigDecimal pbMultiple = BigDecimal.valueOf(1.0);

            if (roic.compareTo(BigDecimal.ZERO) > 0) {
                pbMultiple = pbMultiple.add(roic.multiply(BigDecimal.valueOf(8), MC));
            }

            pbMultiple = pbMultiple.add(profitabilityScore.multiply(BigDecimal.valueOf(0.2), MC));

            // Clamp P/B
            pbMultiple = clamp(pbMultiple, BigDecimal.valueOf(0.5), BigDecimal.valueOf(10));

            bookValueEstimate = bookValue.multiply(pbMultiple, MC);
        }

        // =====================================================
        // METHOD 4: RELATIVE VALUATION (EV/EBITDA)
        // =====================================================

        BigDecimal evEbitdaValue = BigDecimal.ZERO;

        if (ebitda.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal evEbitdaMultiple = BigDecimal.valueOf(8);

            evEbitdaMultiple = evEbitdaMultiple.add(growthScore.multiply(BigDecimal.valueOf(0.8), MC));
            evEbitdaMultiple = evEbitdaMultiple.add(moatScore.multiply(BigDecimal.valueOf(0.5), MC));

            // Clamp EV/EBITDA
            evEbitdaMultiple = clamp(evEbitdaMultiple, BigDecimal.valueOf(4), BigDecimal.valueOf(25));

            BigDecimal enterpriseValue = ebitda.multiply(evEbitdaMultiple, MC);
            evEbitdaValue = enterpriseValue.add(cash, MC).subtract(debt, MC);
        }

        // =====================================================
        // BLEND VALUATIONS
        // =====================================================

        BigDecimal intrinsicValue = BigDecimal.ZERO;
        BigDecimal weightSum = BigDecimal.ZERO;

        // Weight each method based on data quality and company characteristics
        if (earningsValue.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal weight = BigDecimal.valueOf(0.35);
            intrinsicValue = intrinsicValue.add(earningsValue.multiply(weight, MC));
            weightSum = weightSum.add(weight);
        }

        if (fcfValue.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal weight = BigDecimal.valueOf(0.35);
            intrinsicValue = intrinsicValue.add(fcfValue.multiply(weight, MC));
            weightSum = weightSum.add(weight);
        }

        if (bookValueEstimate.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal weight = BigDecimal.valueOf(0.15);
            intrinsicValue = intrinsicValue.add(bookValueEstimate.multiply(weight, MC));
            weightSum = weightSum.add(weight);
        }

        if (evEbitdaValue.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal weight = BigDecimal.valueOf(0.15);
            intrinsicValue = intrinsicValue.add(evEbitdaValue.multiply(weight, MC));
            weightSum = weightSum.add(weight);
        }

        // Normalize by actual weights used
        if (weightSum.compareTo(BigDecimal.ZERO) > 0) {
            intrinsicValue = intrinsicValue.divide(weightSum, MC);
        } else {
            // Fallback: use current market cap
            intrinsicValue = marketCap;
        }

        // =====================================================
        // APPLY MARKET SENTIMENT ADJUSTMENT
        // =====================================================

        // If value score is high, stock may be undervalued
        if (valueScore.compareTo(BigDecimal.valueOf(7)) > 0) {
            intrinsicValue = intrinsicValue.multiply(BigDecimal.valueOf(1.15), MC);
        } else if (valueScore.compareTo(BigDecimal.valueOf(3)) < 0) {
            intrinsicValue = intrinsicValue.multiply(BigDecimal.valueOf(0.90), MC);
        }

        // Convert to price per share
        BigDecimal intrinsicPrice = intrinsicValue.divide(shares, MC);

        // =====================================================
        // SAFETY LIMITS (more conservative)
        // =====================================================

        BigDecimal maxAllowed = currentPrice.multiply(BigDecimal.valueOf(3.0), MC);
        BigDecimal minAllowed = currentPrice.multiply(BigDecimal.valueOf(0.40), MC);

        intrinsicPrice = clamp(intrinsicPrice, minAllowed, maxAllowed);

        LOG.info(
                "Intrinsic valuation for " + financials.symbol() +
                        " => " + intrinsicPrice +
                        " (Current: " + currentPrice +
                        ", Earnings: " + earningsValue.divide(shares, MC).setScale(2, ROUNDING_MODE) +
                        ", FCF: " + fcfValue.divide(shares, MC).setScale(2, ROUNDING_MODE) +
                        ", Book: " + bookValueEstimate.divide(shares, MC).setScale(2, ROUNDING_MODE) +
                        ", EV/EBITDA: " + evEbitdaValue.divide(shares, MC).setScale(2, ROUNDING_MODE) + ")"
        );

        return intrinsicPrice.setScale(DECIMAL_PLACES, ROUNDING_MODE);
    }

    // =========================================================
    // QUALITY SCORE
    // =========================================================

    private BigDecimal calculateQualityScore(
            BigDecimal roic,
            BigDecimal wacc,
            BigDecimal operatingMargin,
            BigDecimal freeCashflow,
            BigDecimal totalRevenue,
            BigDecimal revenueGrowth
    ) {

        BigDecimal spread = roic.subtract(wacc);

        BigDecimal fcfMargin = BigDecimal.ZERO;

        if (totalRevenue.compareTo(BigDecimal.ZERO) != 0) {
            fcfMargin = freeCashflow.divide(totalRevenue, MC);
        }

        BigDecimal roicSpreadScore =
                normalizeLinear(
                        spread,
                        BigDecimal.ZERO,
                        BigDecimal.valueOf(0.15),
                        BigDecimal.ZERO,
                        BigDecimal.TEN
                );

        BigDecimal operatingMarginScore =
                normalizeLinear(
                        operatingMargin,
                        BigDecimal.valueOf(0.05),
                        BigDecimal.valueOf(0.30),
                        BigDecimal.ONE,
                        BigDecimal.TEN
                );

        BigDecimal fcfMarginScore =
                normalizeLinear(
                        fcfMargin,
                        BigDecimal.ZERO,
                        BigDecimal.valueOf(0.20),
                        BigDecimal.ZERO,
                        BigDecimal.TEN
                );

        BigDecimal revenueGrowthScore =
                normalizeLinear(
                        revenueGrowth,
                        BigDecimal.ZERO,
                        BigDecimal.valueOf(0.30),
                        BigDecimal.ZERO,
                        BigDecimal.TEN
                );

        BigDecimal qualityScore =
                roicSpreadScore.multiply(QUALITY_ROIC_SPREAD_WEIGHT, MC)
                        .add(operatingMarginScore.multiply(QUALITY_OPERATING_MARGIN_WEIGHT, MC))
                        .add(fcfMarginScore.multiply(QUALITY_FCF_MARGIN_WEIGHT, MC))
                        .add(revenueGrowthScore.multiply(QUALITY_REVENUE_GROWTH_WEIGHT, MC));

        return clampScore(qualityScore);
    }

    // =========================================================
    // VALUE SCORE
    // =========================================================

    private BigDecimal calculateValueScore(
            BigDecimal peTtm,
            BigDecimal enterpriseValue,
            BigDecimal ebitda,
            BigDecimal evaYield,
            BigDecimal freeCashflow,
            BigDecimal marketCap
    ) {

        BigDecimal evEbitda = BigDecimal.ZERO;

        if (ebitda.compareTo(BigDecimal.ZERO) != 0) {
            evEbitda = enterpriseValue.divide(ebitda, MC);
        }

        BigDecimal fcfYield = BigDecimal.ZERO;

        if (marketCap.compareTo(BigDecimal.ZERO) != 0) {
            fcfYield = freeCashflow.divide(marketCap, MC);
        }

        BigDecimal peScore =
                normalizeInverse(
                        peTtm,
                        BigDecimal.valueOf(40),
                        BigDecimal.TEN,
                        BigDecimal.ONE,
                        BigDecimal.TEN
                );

        BigDecimal evEbitdaScore =
                normalizeInverse(
                        evEbitda,
                        BigDecimal.valueOf(40),
                        BigDecimal.TEN,
                        BigDecimal.ONE,
                        BigDecimal.TEN
                );

        BigDecimal evaYieldScore =
                normalizeLinear(
                        evaYield,
                        BigDecimal.valueOf(-0.05),
                        BigDecimal.valueOf(0.10),
                        BigDecimal.ZERO,
                        BigDecimal.TEN
                );

        BigDecimal fcfYieldScore =
                normalizeLinear(
                        fcfYield,
                        BigDecimal.ZERO,
                        BigDecimal.valueOf(0.10),
                        BigDecimal.ZERO,
                        BigDecimal.TEN
                );

        BigDecimal valueScore =
                peScore.multiply(VALUE_PE_WEIGHT, MC)
                        .add(evEbitdaScore.multiply(VALUE_EVEBITDA_WEIGHT, MC))
                        .add(evaYieldScore.multiply(VALUE_EVAYIELD_WEIGHT, MC))
                        .add(fcfYieldScore.multiply(VALUE_FCFYIELD_WEIGHT, MC));

        return clampScore(valueScore);
    }

    // =========================================================
    // GROWTH SCORE
    // =========================================================

    private BigDecimal calculateGrowthScore(
            BigDecimal revenueGrowth,
            BigDecimal earningsGrowth
    ) {

        BigDecimal revenueGrowthScore =
                normalizeLinear(
                        revenueGrowth,
                        BigDecimal.ZERO,
                        BigDecimal.valueOf(0.30),
                        BigDecimal.ZERO,
                        BigDecimal.TEN
                );

        BigDecimal earningsGrowthScore =
                normalizeLinear(
                        earningsGrowth,
                        BigDecimal.ZERO,
                        BigDecimal.valueOf(0.30),
                        BigDecimal.ZERO,
                        BigDecimal.TEN
                );

        BigDecimal growthScore =
                revenueGrowthScore.multiply(GROWTH_REVENUE_WEIGHT, MC)
                        .add(earningsGrowthScore.multiply(GROWTH_EARNINGS_WEIGHT, MC));

        return clampScore(growthScore);
    }

    // =========================================================
    // MOMENTUM SCORE
    // =========================================================

    private BigDecimal calculateMomentumScore(
            BigDecimal stock52WeekChange,
            BigDecimal earningsGrowth,
            BigDecimal revenueGrowth,
            String recommendationKey
    ) {

        BigDecimal priceMomentumScore =
                normalizeLinear(
                        stock52WeekChange,
                        BigDecimal.valueOf(-0.20),
                        BigDecimal.valueOf(0.40),
                        BigDecimal.ZERO,
                        BigDecimal.TEN
                );

        BigDecimal earningsMomentumScore =
                normalizeLinear(
                        earningsGrowth,
                        BigDecimal.valueOf(-0.10),
                        BigDecimal.valueOf(0.30),
                        BigDecimal.ZERO,
                        BigDecimal.TEN
                );

        BigDecimal revenueMomentumScore =
                normalizeLinear(
                        revenueGrowth,
                        BigDecimal.valueOf(-0.05),
                        BigDecimal.valueOf(0.25),
                        BigDecimal.ZERO,
                        BigDecimal.TEN
                );

        BigDecimal analystMomentumScore;

        switch (recommendationKey) {
            case "strong_buy":
                analystMomentumScore = BigDecimal.TEN;
                break;
            case "buy":
                analystMomentumScore = BigDecimal.valueOf(8);
                break;
            case "hold":
                analystMomentumScore = BigDecimal.valueOf(5);
                break;
            case "underperform":
                analystMomentumScore = BigDecimal.valueOf(2);
                break;
            case "sell":
                analystMomentumScore = BigDecimal.ZERO;
                break;
            default:
                analystMomentumScore = BigDecimal.valueOf(5);
        }

        BigDecimal momentumScore =
                priceMomentumScore.multiply(MOMENTUM_PRICE_WEIGHT, MC)
                        .add(earningsMomentumScore.multiply(MOMENTUM_EARNINGS_WEIGHT, MC))
                        .add(revenueMomentumScore.multiply(MOMENTUM_REVENUE_WEIGHT, MC))
                        .add(analystMomentumScore.multiply(MOMENTUM_ANALYST_WEIGHT, MC));

        return clampScore(momentumScore);
    }

    // =========================================================
    // PROFITABILITY SCORE
    // =========================================================

    private BigDecimal calculateProfitabilityScore(
            BigDecimal roic,
            BigDecimal wacc
    ) {

        BigDecimal spread = roic.subtract(wacc);

        BigDecimal spreadScore =
                normalizeLinear(
                        spread,
                        BigDecimal.ZERO,
                        BigDecimal.valueOf(0.15),
                        BigDecimal.ZERO,
                        BigDecimal.TEN
                );

        BigDecimal roicLevelScore =
                normalizeLinear(
                        roic,
                        BigDecimal.valueOf(0.05),
                        BigDecimal.valueOf(0.25),
                        BigDecimal.ONE,
                        BigDecimal.TEN
                );

        BigDecimal profitabilityScore =
                spreadScore.multiply(PROFITABILITY_SPREAD_WEIGHT, MC)
                        .add(roicLevelScore.multiply(PROFITABILITY_ROIC_LEVEL_WEIGHT, MC));

        return clampScore(profitabilityScore);
    }

    // =========================================================
    // MOAT SCORE
    // =========================================================

    private BigDecimal calculateMoatScore(
            BigDecimal grossProfit,
            BigDecimal operatingMargin,
            BigDecimal roic,
            BigDecimal beta,
            BigDecimal totalRevenue
    ) {

        BigDecimal grossMargin = BigDecimal.ZERO;

        if (totalRevenue.compareTo(BigDecimal.ZERO) != 0) {
            grossMargin = grossProfit.divide(totalRevenue, MC);
        }

        BigDecimal grossMarginScore =
                normalizeLinear(
                        grossMargin,
                        BigDecimal.valueOf(0.20),
                        BigDecimal.valueOf(0.75),
                        BigDecimal.ONE,
                        BigDecimal.TEN
                );

        BigDecimal operatingMarginScore =
                normalizeLinear(
                        operatingMargin,
                        BigDecimal.valueOf(0.05),
                        BigDecimal.valueOf(0.30),
                        BigDecimal.ONE,
                        BigDecimal.TEN
                );

        BigDecimal roicConsistencyScore =
                normalizeLinear(
                        roic,
                        BigDecimal.ZERO,
                        BigDecimal.valueOf(0.30),
                        BigDecimal.ZERO,
                        BigDecimal.TEN
                );

        BigDecimal lowBetaStabilityScore =
                normalizeInverse(
                        beta,
                        BigDecimal.valueOf(2.0),
                        BigDecimal.valueOf(0.6),
                        BigDecimal.ZERO,
                        BigDecimal.TEN
                );

        BigDecimal moatScore =
                grossMarginScore.multiply(MOAT_GROSS_MARGIN_WEIGHT, MC)
                        .add(operatingMarginScore.multiply(MOAT_OPERATING_MARGIN_WEIGHT, MC))
                        .add(roicConsistencyScore.multiply(MOAT_ROIC_CONSISTENCY_WEIGHT, MC))
                        .add(lowBetaStabilityScore.multiply(MOAT_LOW_BETA_STABILITY_WEIGHT, MC));

        return clampScore(moatScore);
    }

    // =========================================================
    // FINANCIAL STRENGTH SCORE
    // =========================================================

    private BigDecimal calculateFinancialStrengthScore(
            BigDecimal totalDebt,
            BigDecimal totalStockholderEquity,
            BigDecimal cash,
            BigDecimal currentRatio
    ) {

        BigDecimal debtToEquity = BigDecimal.ZERO;

        if (totalStockholderEquity.compareTo(BigDecimal.ZERO) != 0) {
            debtToEquity = totalDebt.divide(totalStockholderEquity, MC);
        }

        BigDecimal cashToDebt = BigDecimal.ZERO;

        if (totalDebt.compareTo(BigDecimal.ZERO) != 0) {
            cashToDebt = cash.divide(totalDebt, MC);
        }

        BigDecimal debtToEquityScore =
                normalizeInverse(
                        debtToEquity,
                        BigDecimal.valueOf(2.0),
                        BigDecimal.valueOf(0.2),
                        BigDecimal.ONE,
                        BigDecimal.TEN
                );

        BigDecimal currentRatioScore =
                normalizeLinear(
                        currentRatio,
                        BigDecimal.ONE,
                        BigDecimal.valueOf(3.0),
                        BigDecimal.ZERO,
                        BigDecimal.TEN
                );

        BigDecimal cashToDebtScore =
                normalizeLinear(
                        cashToDebt,
                        BigDecimal.ZERO,
                        BigDecimal.ONE,
                        BigDecimal.ZERO,
                        BigDecimal.TEN
                );

        BigDecimal financialStrengthScore =
                debtToEquityScore.multiply(FS_DEBT_EQUITY_WEIGHT, MC)
                        .add(currentRatioScore.multiply(FS_CURRENT_RATIO_WEIGHT, MC))
                        .add(cashToDebtScore.multiply(FS_CASH_DEBT_WEIGHT, MC));

        return clampScore(financialStrengthScore);
    }

    // =========================================================
// FINAL SCORE
// =========================================================

    private BigDecimal calculateFinalScore(
            BigDecimal qualityScore,
            BigDecimal valueScore,
            BigDecimal momentumScore,
            BigDecimal profitabilityScore,
            BigDecimal financialStrengthScore,
            BigDecimal growthScore,
            BigDecimal moatScore
    ) {

        BigDecimal finalScore =
                qualityScore.multiply(FINAL_QUALITY_WEIGHT, MC)
                        .add(valueScore.multiply(FINAL_VALUE_WEIGHT, MC))
                        .add(growthScore.multiply(FINAL_GROWTH_WEIGHT, MC))
                        .add(profitabilityScore.multiply(FINAL_PROFITABILITY_WEIGHT, MC))
                        .add(momentumScore.multiply(FINAL_MOMENTUM_WEIGHT, MC))
                        .add(financialStrengthScore.multiply(FINAL_FINANCIAL_STRENGTH_WEIGHT, MC))
                        .add(moatScore.multiply(FINAL_MOAT_WEIGHT, MC));

        return clampScore(finalScore);
    }

    // =========================================================
    // STATUS
    // =========================================================

    private String classifyStatus(
            BigDecimal roic,
            BigDecimal wacc,
            BigDecimal qualityScore,
            BigDecimal valueScore,
            BigDecimal growthScore
    ) {

        if (roic.compareTo(wacc) > 0
                && qualityScore.compareTo(BigDecimal.valueOf(8)) >= 0
                && growthScore.compareTo(BigDecimal.valueOf(6)) >= 0) {

            return "QUALITY_COMPOUNDER";

        } else if (valueScore.compareTo(BigDecimal.valueOf(8)) >= 0
                && qualityScore.compareTo(BigDecimal.valueOf(5)) >= 0) {

            return "VALUE_BUY";

        } else if (growthScore.compareTo(BigDecimal.valueOf(8)) >= 0
                && qualityScore.compareTo(BigDecimal.valueOf(6)) >= 0) {

            return "HIGH_GROWTH";

        } else if (growthScore.compareTo(BigDecimal.valueOf(8)) >= 0
                && roic.compareTo(wacc) < 0) {

            return "SPECULATIVE";

        } else if (roic.compareTo(wacc) < 0) {

            return "DESTROYING_VALUE";

        }

        return "UNKNOWN";
    }

    // =========================================================
    // HELPERS
    // =========================================================

    private BigDecimal clampScore(BigDecimal score) {
        return score.max(BigDecimal.ZERO)
                .min(BigDecimal.TEN)
                .setScale(DECIMAL_PLACES, ROUNDING_MODE);
    }

    private BigDecimal normalizeLinear(
            BigDecimal value,
            BigDecimal minVal,
            BigDecimal maxVal,
            BigDecimal minScore,
            BigDecimal maxScore
    ) {

        if (maxVal.subtract(minVal).compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.valueOf(5);
        }

        BigDecimal normalized =
                value.subtract(minVal)
                        .divide(maxVal.subtract(minVal), MC)
                        .multiply(maxScore.subtract(minScore), MC)
                        .add(minScore);

        return clamp(normalized, minScore, maxScore);
    }

    private BigDecimal normalizeInverse(
            BigDecimal value,
            BigDecimal minVal,
            BigDecimal maxVal,
            BigDecimal minScore,
            BigDecimal maxScore
    ) {

        if (maxVal.subtract(minVal).compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.valueOf(5);
        }

        BigDecimal normalized =
                BigDecimal.ONE.subtract(
                                value.subtract(minVal)
                                        .divide(maxVal.subtract(minVal), MC)
                        )
                        .multiply(maxScore.subtract(minScore), MC)
                        .add(minScore);

        return clamp(normalized, minScore, maxScore);
    }

    private BigDecimal clamp(
            BigDecimal value,
            BigDecimal min,
            BigDecimal max
    ) {
        return value.max(min).min(max);
    }

    private BigDecimal safe(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
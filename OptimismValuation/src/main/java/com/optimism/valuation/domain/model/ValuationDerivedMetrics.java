package com.optimism.valuation.domain.model;

import java.math.BigDecimal;

public record ValuationDerivedMetrics(
        BigDecimal capitalInvested,
        BigDecimal nopat,
        BigDecimal roic,
        BigDecimal wacc,
        BigDecimal evaYield
) {}

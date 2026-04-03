package com.optimism.valuation.domain.port;

import java.math.BigDecimal;

public interface SovereignBondYieldProvider {

    BigDecimal get10YearYield(String country);
}
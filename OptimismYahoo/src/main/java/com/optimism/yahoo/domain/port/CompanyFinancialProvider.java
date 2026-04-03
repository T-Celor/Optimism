package com.optimism.yahoo.domain.port;

import com.optimism.yahoo.domain.model.CompanyFinancialData;

public interface CompanyFinancialProvider {

    CompanyFinancialData retrieve(String symbol);
}
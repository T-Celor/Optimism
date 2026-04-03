package com.optimism.backtest.domain.service;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.Map;

/**
 * Simple currency conversion service used by the back‑test pipeline.
 * For now it performs a no‑op conversion (identity) – the price series are returned unchanged.
 * This placeholder satisfies the compilation requirements and can be extended later to
 * perform real FX rate look‑ups or integrate with an external conversion provider.
 */
@ApplicationScoped
public class CurrencyConverter {

    /**
     * Convert the supplied price series to the target currency if needed.
     * The current implementation simply returns the original map unchanged.
     *
     * @param priceSeries a map of ticker symbols to price arrays
     * @return the (possibly converted) price series map
     */
    public Map<String, double[]> convertIfNeeded(Map<String, double[]> priceSeries) {
        // No conversion logic required at the moment – return the input directly.
        return priceSeries;
    }
}

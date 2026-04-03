package com.optimism.core.entity;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.Map;

/**
 * A placeholder CurrencyConverter service.
 *
 * In the current implementation the back‑test module does not require actual currency conversion,
 * therefore this class simply returns the provided price series unchanged. It is annotated with
 * {@code @ApplicationScoped} so it can be injected via CDI where needed (e.g., in
 * {@code BacktestService}).
 */
@ApplicationScoped
public class CurrencyConverter {
    /**
     * No‑op conversion – returns the supplied price series map unchanged.
     *
     * @param priceSeries map of ticker symbols to price arrays
     * @return the same map instance (no conversion performed)
     */
    public Map<String, double[]> convertIfNeeded(Map<String, double[]> priceSeries) {
        return priceSeries;
    }
}

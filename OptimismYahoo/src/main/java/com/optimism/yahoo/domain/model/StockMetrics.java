package com.optimism.yahoo.domain.model;

import java.util.List;

public class StockMetrics {
    private final String ticker;
    private final String name;
    private final float startValue;
    private final float endValue;
    private final float cagr;
    private final float volatility;
    private final float drawdown;
    private final float sharpeRatio;
    private final float recoveryRatio;
    private final float dividend;
    private final float pe;
    private final float roe;
    private final List<Long> timestamps;
    private final List<Float> values;

    public StockMetrics(String ticker, String name, float startValue, float endValue, float cagr, float volatility, 
                        float drawdown, float sharpeRatio, float recoveryRatio, float dividend, float pe, float roe, 
                        List<Long> timestamps, List<Float> values) {
        this.ticker = ticker;
        this.name = name;
        this.startValue = startValue;
        this.endValue = endValue;
        this.cagr = cagr;
        this.volatility = volatility;
        this.drawdown = drawdown;
        this.sharpeRatio = sharpeRatio;
        this.recoveryRatio = recoveryRatio;
        this.dividend = dividend;
        this.pe = pe;
        this.roe = roe;
        this.timestamps = timestamps;
        this.values = values;
    }

    // Getters
    public String getTicker() { return ticker; }
    public String getName() { return name; }
    public float getStartValue() { return startValue; }
    public float getEndValue() { return endValue; }
    public float getCagr() { return cagr; }
    public float getVolatility() { return volatility; }
    public float getDrawdown() { return drawdown; }
    public float getSharpeRatio() { return sharpeRatio; }
    public float getRecoveryRatio() { return recoveryRatio; }
    public float getDividend() { return dividend; }
    public float getPe() { return pe; }
    public float getRoe() { return roe; }
    public List<Long> getTimestamps() { return timestamps; }
    public List<Float> getValues() { return values; }
}

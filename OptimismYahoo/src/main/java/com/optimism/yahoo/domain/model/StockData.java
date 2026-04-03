package com.optimism.yahoo.domain.model;

import java.util.List;

public class StockData {
    private final String ticker;
    private final String name;
    private final List<Long> timestamps;
    private final List<Float> values;
    private final float dividend;
    private final float pe;
    private final float roe;

    public StockData(String ticker, String name, List<Long> timestamps, List<Float> values, float dividend, float pe, float roe) {
        this.ticker = ticker;
        this.name = name;
        this.timestamps = timestamps;
        this.values = values;
        this.dividend = dividend;
        this.pe = pe;
        this.roe = roe;
    }

    public String getTicker() { return ticker; }
    public String getName() { return name; }
    public List<Long> getTimestamps() { return timestamps; }
    public List<Float> getValues() { return values; }
    public float getDividend() { return dividend; }
    public float getPe() { return pe; }
    public float getRoe() { return roe; }
}
